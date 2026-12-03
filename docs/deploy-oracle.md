# Deploy no Oracle Cloud Free Tier (always-on)

## 1. Criar a VM

1. No cadastro do Oracle Cloud, crie uma instância Compute:
   - Shape: **VM.Standard.A1.Flex** (Ampere ARM, Always Free) — 2 OCPU / 12GB RAM é suficiente.
   - Imagem: Ubuntu 22.04 (ARM).
   - Gere/baixe a chave SSH.
2. Na seção de rede da instância, abra as portas no **Security List** da VCN: `22` (SSH), `80` e `443` (HTTP/HTTPS).

## 2. Acessar e instalar Docker

```bash
ssh -i sua-chave.key ubuntu@IP_DA_VM

curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
# saia e entre de novo no SSH para o grupo valer
sudo apt update && sudo apt install -y docker-compose-plugin
```

A Oracle também tem um firewall interno (`iptables`) na própria VM, além do Security List. Libere as portas:

```bash
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

## 3. Apontar o domínio

Aponte um registro DNS tipo A (`api.seudominio.com`) para o IP público da VM. Sem domínio próprio, dá pra usar um subdomínio grátis (ex. DuckDNS) — o Caddy emite HTTPS automaticamente via Let's Encrypt desde que a porta 80/443 esteja acessível e o domínio resolva para a VM.

## 4. Subir a aplicação

```bash
git clone <url-do-repo> friopar-back
cd friopar-back
cp .env.example .env
nano .env   # preencha DB_PASSWORD, API_DOMAIN, segredos, etc.

# se usar certificado A1 da nota fiscal:
mkdir -p certs
scp -i sua-chave.key certificado.pfx ubuntu@IP_DA_VM:~/friopar-back/certs/

docker compose -f docker-compose.prod.yml up -d --build
```

Verifique:

```bash
docker compose -f docker-compose.prod.yml logs -f app
curl https://api.seudominio.com/actuator/health   # se tiver actuator; senão teste um endpoint real
```

## 5. Atualizações futuras

```bash
cd friopar-back
git pull
docker compose -f docker-compose.prod.yml up -d --build
```

## 6. Frontend

Hospede o frontend separadamente no **Vercel** ou **Netlify** (free tier, sem necessidade de VM):

1. Conecte o repositório do frontend na plataforma escolhida.
2. Configure a variável de ambiente de build apontando para `https://api.seudominio.com`.
3. Deploy automático a cada push.

Isso mantém o front sempre "quente" (CDN estático) e o back always-on na VM Oracle.
