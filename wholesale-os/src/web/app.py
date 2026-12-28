"""Builds the web app: security rules first, then the pages."""
import json
from pathlib import Path
from urllib.parse import urlsplit

from fastapi import FastAPI, Request
from fastapi.responses import HTMLResponse, JSONResponse, RedirectResponse
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates

import config
import db
import leads
import vault

HERE = Path(__file__).parent
MB = 1024 * 1024
templates = Jinja2Templates(directory=HERE / "templates")


class LoginNeeded(Exception):
    pass


class Problem(Exception):
    """Something the owner can fix. Shown in plain words."""


def _money(n):
    return "-" if n is None else f"-${abs(n):,.0f}" if n < 0 else f"${n:,.0f}"


def _when(text):
    moment = db.parse(text)
    if not moment:
        return ""
    local = moment if len(text) == 10 else moment.astimezone(db.local_tz())
    return f"{local:%b} {local.day}" + ("" if len(text) == 10 else f", {local.hour % 12 or 12}:{local:%M} {'a.m.' if local.hour < 12 else 'p.m.'}")


templates.env.filters.update(money=_money, when=_when, phone=lambda e: vault.pretty_phone(vault.unlock(e)) if e else "",
                             unlock=vault.unlock, loads=lambda t: json.loads(t or "null"),
                             words=lambda t: str(t or "").replace("_", " "))
templates.env.globals.update(brand=config.brand, dry_run=config.dry_run, settings=config.settings, CHANNELS=leads.CHANNELS, SIGNALS=leads.SIGNALS,
                             temperature=leads.temperature, PILLARS=leads.PILLARS)


def page(request, name, **data):
    return templates.TemplateResponse(request, name, {"path": request.url.path, **data})


def same_site(request):
    """Browsers say where a form came from. A form posted from another website is refused."""
    origin = request.headers.get("origin")
    if origin and origin != "null":
        return urlsplit(origin).netloc == request.headers.get("host")
    return request.headers.get("sec-fetch-site") in ("same-origin", "none")


def create_app():
    app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)

    @app.middleware("http")
    async def guard(request: Request, call_next):
        path = request.url.path
        size = int(request.headers.get("content-length") or 0)
        if size > (300 if path == "/import" else 20) * MB:
            return HTMLResponse("That file is too large.", 413)
        if request.method not in ("GET", "HEAD") and not path.startswith("/hooks/") and not same_site(request):
            return HTMLResponse("This form was sent from another website, so it was refused.", 403)
        reply = await call_next(request)
        reply.headers.update({
            "Content-Security-Policy": "default-src 'self'; img-src 'self' data: blob:; object-src 'none'; base-uri 'none'; "
                                       "form-action 'self'; frame-ancestors 'none'",
            "X-Content-Type-Options": "nosniff", "Referrer-Policy": "same-origin",
            "Permissions-Policy": "geolocation=(self), camera=(self), microphone=()"})
        if not path.startswith("/static/"):
            reply.headers["Cache-Control"] = "no-store"
        if config.base_url().startswith("https://"):
            reply.headers["Strict-Transport-Security"] = "max-age=31536000"
        return reply

    @app.exception_handler(LoginNeeded)
    async def to_login(request, _):
        return RedirectResponse("/login", 303)

    @app.exception_handler(Problem)
    async def show_problem(request, problem):
        reply = page(request, "problem.html", text=str(problem), back=request.headers.get("referer") or "/")
        reply.status_code = 400
        return reply

    from web import hooks, pages, public
    app.mount("/static", StaticFiles(directory=HERE / "static"), name="static")
    app.include_router(public.router)
    app.include_router(hooks.router)
    app.include_router(pages.router)

    @app.get("/healthz")
    def health():
        return JSONResponse({"ok": True})

    return app


def connection():
    conn = db.connect()
    try:
        yield conn
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()
