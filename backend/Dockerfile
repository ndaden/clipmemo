# --- Build stage ---
FROM node:22-alpine AS builder

WORKDIR /app

COPY package*.json tsconfig.json ./
RUN npm ci

COPY src ./src
RUN npm run build

# --- Production runner stage ---
FROM node:22-alpine AS runner

WORKDIR /app
ENV NODE_ENV=production
ENV PORT=3000
ENV HOST=0.0.0.0

COPY package*.json ./
RUN npm ci --omit=dev && npm cache clean --force

COPY --from=builder /app/dist ./dist

# Ensure data directory exists and is writable by non-root node user
RUN mkdir -p /app/data && chown -R node:node /app/data

# Run as non-root user for container security
USER node

EXPOSE 3000

CMD ["node", "dist/index.js"]
