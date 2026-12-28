# The claude command that the writing helpers use. It needs Node, so it is fetched in its own stage.
FROM node:22-slim AS claude
RUN npm install -g @anthropic-ai/claude-code

FROM python:3.13-slim
COPY --from=claude /usr/local/bin/node /usr/local/bin/node
COPY --from=claude /usr/local/lib/node_modules/@anthropic-ai /usr/local/lib/node_modules/@anthropic-ai
COPY --from=claude /usr/local/bin/claude /usr/local/bin/claude
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
RUN useradd --create-home moxie && mkdir -p data && chown -R moxie data
USER moxie
HEALTHCHECK --interval=60s --timeout=5s CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/healthz')"]
CMD ["python", "src/cli.py", "serve", "--host", "0.0.0.0"]
