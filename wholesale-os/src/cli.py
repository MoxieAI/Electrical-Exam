"""Command line. Run `python src/cli.py` to see the commands."""
import argparse
import getpass
import sys

import config


def init(_):
    """Create .env with a fresh encryption key, and the database."""
    import vault
    env = config.ROOT / ".env"
    if env.exists():
        print(".env already exists, left alone.")
    else:
        text = (config.ROOT / ".env.example").read_text().replace("ENCRYPTION_KEY=", f"ENCRYPTION_KEY={vault.new_key()}", 1)
        env.touch(mode=0o600)
        env.write_text(text)
        print("Created .env. Keep a copy of ENCRYPTION_KEY somewhere safe: without it your phone numbers cannot be read.")
    import db
    db.connect().close()
    print(f"Database ready at {config.db_path()}")


def password(_):
    """Set the password for the dashboard."""
    import db
    from web import auth
    first = getpass.getpass("New password: ") if sys.stdin.isatty() else sys.stdin.readline().strip()
    if sys.stdin.isatty() and first != getpass.getpass("Again: "):
        sys.exit("They did not match.")
    conn = db.connect()
    auth.set_password(conn, first)
    conn.commit()
    print("Password saved.")


def serve(args):
    """Run the dashboard and the clock together."""
    import threading
    import time
    import uvicorn
    import db
    import orchestrator
    from web.app import create_app

    def clock():
        conn = db.connect()
        while True:
            try:
                orchestrator.tick(conn)
            except Exception as problem:             # noqa: BLE001 - the clock must keep running
                print("clock:", problem, file=sys.stderr)
                conn.rollback()
            time.sleep(60)

    if not args.no_clock:
        threading.Thread(target=clock, daemon=True).start()
    uvicorn.run(create_app(), host=args.host, port=args.port, server_header=False)


def run(args):
    """Run one worker now."""
    import db
    import orchestrator
    jobs = {name.replace(" ", "-"): step for name, _, step in orchestrator.SCHEDULE}
    if args.job not in jobs:
        sys.exit("Pick one: " + ", ".join(jobs))
    result = jobs[args.job](db.connect())
    print({k: v for k, v in (result or {}).items() if k in ("status", "rows", "note")})


def restore(args):
    """Unlock a backup into a new database file."""
    from reports import upkeep
    upkeep.restore(args.file, args.to)
    print(f"Restored to {args.to}")


def demo(_):
    """Fill an empty database with made-up Las Vegas records so you can look around."""
    import db
    import demo_data
    print(demo_data.load(db.connect()))


def main():
    parser = argparse.ArgumentParser(prog="cli.py", description="Moxie Family Capital deal system")
    sub = parser.add_subparsers(required=True, metavar="command")
    for name, func in {"init": init, "password": password, "demo": demo}.items():
        sub.add_parser(name, help=func.__doc__).set_defaults(func=func)
    p = sub.add_parser("serve", help=serve.__doc__)
    p.add_argument("--host", default="127.0.0.1")
    p.add_argument("--port", type=int, default=8000)
    p.add_argument("--no-clock", action="store_true", help="dashboard only, no scheduled jobs")
    p.set_defaults(func=serve)
    p = sub.add_parser("run", help=run.__doc__)
    p.add_argument("job")
    p.set_defaults(func=run)
    p = sub.add_parser("restore", help=restore.__doc__)
    p.add_argument("file")
    p.add_argument("to")
    p.set_defaults(func=restore)
    args = parser.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
