# Self-host do backend na sua máquina com Cloudflare Tunnel

O front (`friopar-front`) continua na Vercel — isso aqui é só o backend (Spring Boot + Postgres) rodando local em Docker, exposto via Cloudflare Tunnel em `api.vindrise.com.br`. Nenhuma porta precisa ser aberta no roteador.

Como o domínio `vindrise.com.br` já está gerenciado no Cloudflare, não precisa adicionar zona nem mexer em nameservers — só criar o tunnel.

## 1. Criar o Tunnel (uma vez, no dashboard)

1. Acesse https://one.dash.cloudflare.com → **Networks → Tunnels → Create a tunnel**.
2. Escolha **Cloudflared**, nome `friopar-back`.
3. Na tela do comando Docker, copie só o **token** (string depois de `--token`) → vai no `.env` como `CLOUDFLARE_TUNNEL_TOKEN`.
4. Na aba **Public Hostname** do tunnel, adicione:
   - Subdomain: `api` · Domain: `vindrise.com.br` · Service: `HTTP` → `app:8000`

   (`app` é o nome do serviço no `docker-compose.selfhost.yml` — resolve porque o `cloudflared` está na mesma rede Docker `web`.)

Isso cria automaticamente o registro DNS `api.vindrise.com.br` apontando pro tunnel — não precisa criar CNAME manualmente.

## 2. Configurar o `.env`

```bash
cp .env.example .env
```

Preencha pelo menos: `DB_PASSWORD`, `APP_JWT_SECRET`, `CLOUDFLARE_TUNNEL_TOKEN` (passo 1.3), e os dados reais de `MP_*`, `MELHOR_ENVIO_*`, `NFE_*` que você já usa.

## 3. Revisar antes de subir

```bash
docker compose -f docker-compose.selfhost.yml config
```

Só renderiza o compose final — não inicia nada. Bom momento pra conferir.

## 4. Subir

```bash
docker compose -f docker-compose.selfhost.yml up -d --build
```

```bash
docker compose -f docker-compose.selfhost.yml logs -f cloudflared
docker compose -f docker-compose.selfhost.yml logs -f app
```

O log do `cloudflared` deve mostrar `Registered tunnel connection`. Depois disso, `https://api.vindrise.com.br` já responde.

## 5. Atualizar o front (Vercel) pra apontar pro novo backend

O front já tem `src/environments/environment.prod.ts` com `apiUrl: 'https://api.vindrise.com.br'` e CORS no backend já liberado pra `https://vindrise.com.br` (via `CORS_ALLOWED_ORIGINS` no `.env`). Só precisa comitar e dar push no `friopar-front` — a Vercel builda e publica automaticamente.

```bash
cd ../friopar-front
git add src/environments/environment.prod.ts angular.json .gitignore
git commit -m "build: aponta producao para api.vindrise.com.br"
git push
```

## 6. Atualizações futuras do backend

```bash
git pull
docker compose -f docker-compose.selfhost.yml up -d --build
```

## 7. "Always-on" na sua máquina

Fica no ar enquanto o PC estiver ligado, Docker Desktop rodando e a internet de casa estável. Pra reduzir queda:
- Desative suspensão automática (Configurações → Energia → "Nunca").
- Configure o Docker Desktop pra iniciar com o Windows.
- Evite reinício automático do Windows Update fora do horário (Configurações → Windows Update → horas ativas).

Se mais pra frente precisar de disponibilidade mais séria, a VM Oracle Always Free continua sendo a opção mais confiável — ver `docs/deploy-oracle.md`.
