# Roadmap — transição pra e-commerce próprio

## Contexto

Hoje o site é um catálogo que só reflete o que está ativo no Mercado Livre
(sync ao vivo via `ProductService`, sem persistência própria de produto). O
objetivo é parar de depender do ML como fonte de verdade e ter checkout,
pagamento, frete e nota fiscal própria — com baixo custo fixo, já que o
volume mensal de vendas é baixo.

## Provedores escolhidos (e por quê)

| Área | Provedor | Por quê |
|---|---|---|
| Pagamento | **Mercado Pago** (Checkout Pro) | Pix + cartão, sem mensalidade, só taxa por venda aprovada. API bem documentada, webhook de confirmação direto. |
| Frete | **Melhor Envio** | Cotação multi-transportadora (Correios, Jadlog etc.) por CEP, sem mensalidade, paga só a etiqueta que emitir. |
| Nota fiscal | **Focus NFe** (avulso) ou **Bling** (grátis até um limite mensal) | Baixo volume → cobrança por nota emitida compensa mais que ERP fiscal com mensalidade fixa. Qualquer um atende Simples Nacional. |

Nenhum desses eu consigo configurar sozinho — todos exigem conta própria sua
e credenciais reais (não vou criar conta nem inventar chave de API).

## Fases

- [x] **1. Catálogo de produtos, estoque e preço** — produto passa a existir
  de verdade no Postgres (não só como "override" em cima do que vem do ML).
  Campo `source` (`ML` | `MANUAL`) pra migração gradual, sem quebrar a
  sincronização atual. **Feito**: entidade `Product` própria (tabela
  `products`, migração V5), CRUD completo no painel admin (Produtos →
  "+ Novo produto manual"), catálogo agora mescla ML + manual, e o site
  deixou de quebrar inteiro quando o Mercado Livre falha (cada fonte é
  tentada separadamente).
- [ ] **2. Carrinho com frete por CEP (Melhor Envio)** — depende de você ter
  conta no Melhor Envio e gerar um token de API.
- [ ] **3. Checkout com Pix e cartão (Mercado Pago)** — depende de conta
  Mercado Pago + access token (sandbox pra testar, produção depois).
- [ ] **4. Webhook de confirmação de pagamento** — só faz sentido depois do
  item 3 estar configurado com credenciais reais; webhook precisa de uma URL
  pública (não `localhost`), então também depende de onde o site for hospedado.
- [x] **5. Painel administrativo de pedidos** — **modelo de dados pronto**:
  tabelas `orders`/`order_items` (migração V6), tela "Pedidos" no admin com
  estado vazio honesto. Falta só o checkout (item 3) começar a criar pedidos
  de verdade — a tela já está pronta pra plugar.
- [ ] **6. Nota fiscal + código de rastreio** — depende de você definir
  regime tributário, ter o CNPJ homologado no provedor de NFe escolhido, e
  decidir se usa certificado A1 próprio ou o do provedor.
- [ ] **7. Etiquetas e atualização de entrega** — depende do Melhor Envio
  configurado (item 2).
- [ ] **8. Automação fiscal via API** — por último, só quando o volume de
  vendas realmente justificar automatizar (hoje seria prematuro).

## O que foi feito nesta rodada (zero credencial externa necessária)

- [x] Header fixo da área admin.
- [x] Gestão de e-mails administradores direto no painel (antes era config fixa).
- [x] Log de auditoria (Hibernate Envers) nas tabelas administrativas,
  incluindo produtos manuais.
- [x] Busca real no site (sugestões ao digitar, últimos pesquisados,
  filtros de preço e estoque).
- [x] Início da Fase 1: entidade `Product` própria no banco, com `source`
  (`ML`/`MANUAL`), admin consegue criar/editar/excluir produto manual
  direto no painel, sem precisar que ele exista no Mercado Livre. Vitrine e
  página de produto já tratam os dois casos (CTA de WhatsApp em vez de link
  falso pro Mercado Livre quando o produto é manual).
- [x] Painel admin ganhou a seção "Pedidos" com o modelo de dados pronto
  (`orders`/`order_items`, mesmo sem checkout ainda gerando pedidos de
  verdade) — fica pronta pra plugar quando o checkout existir.

## O que fica esperando você

Quando você tiver as contas/credenciais dos três provedores, é só colar os
tokens em variáveis de ambiente (mesmo padrão já usado pro Google:
`GOOGLE_CLIENT_ID`) e eu sigo com as fases 2–8.
