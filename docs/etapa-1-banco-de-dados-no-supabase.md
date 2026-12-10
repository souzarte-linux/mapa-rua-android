> **Substituída:** o app usa a chave publicável e login por RPC; as coordenadas ficam em colunas de `residences`. Ver [posicao-das-residencias.md](posicao-das-residencias.md).

# ETAPA 1: Banco de dados no Supabase

## Arquivos criados/alterados
- `supabase/config.toml` — configuração inicial gerada com `supabase init`, com `enable_anonymous_sign_ins = false` e portas locais ajustadas para a faixa `5433x` para evitar conflito com outro projeto local em execução.
- `supabase/migrations/20261209181350_create_mapped_houses.sql` — migração gerada com `supabase migration new create_mapped_houses` contendo a tabela `public.mapped_houses`, constraints, índice, políticas de RLS e permissões da Data API.

## Revisão do SQL (conforme documentação oficial do Supabase)
Nenhum ajuste foi necessário no SQL base da migração; ele já segue integralmente as boas práticas recomendadas:
- **RLS habilitado** (`alter table public.mapped_houses enable row level security`).
- **Desempenho em RLS**: uso de `(select auth.uid()) = user_id` (avaliação única por consulta em vez de por linha) e escopo explícito `to authenticated`.
- **Índice de suporte ao RLS e listagem**: `mapped_houses_user_captured_idx` em `(user_id, captured_at desc)`.
- **Integridade no `UPDATE`**: política `mapped_houses_update_own` com `using` e `with check`, impedindo reatribuição de `user_id`.
- **Exposição na Data API**: `revoke all on public.mapped_houses from anon` e `grant select, insert, update, delete on public.mapped_houses to authenticated`.
- **Coordenadas**: `latitude` e `longitude` como `double precision` (WGS 84, EPSG:4326) com constraints de faixa (`-90..90` e `-180..180`).

## Resultados das verificações (ambiente local `supabase start`)
1. **Advisors (`supabase db advisors`)**:
   - Resultado: `No issues found` (nenhum alerta de segurança ou performance).
2. **Teste de RLS com dois usuários distintos (A e B)**:
   - Usuário A inseriu e leu o próprio registro (`A_SELECT_COUNT = 1`).
   - Usuário B obteve `0` linhas no `SELECT` (`B_SELECT_COUNT = 0`), `UPDATE 0`, `DELETE 0`, e recebeu erro `42501: new row violates row-level security policy for table "mapped_houses"` ao tentar inserir com o `user_id` de A.
   - Usuário A recebeu erro `42501: new row violates row-level security policy for table "mapped_houses"` ao tentar alterar o `user_id` de seu registro para o de B.
   - Role `anon` recebeu `permission denied for table mapped_houses` ao tentar consultar a tabela.
3. **Idempotência de Upsert**:
   - Dois `INSERT ... ON CONFLICT (id) DO UPDATE` com o mesmo `id` resultaram em exatamente `1` linha na tabela (`UPSERT_COUNT_AND_VALUE = 1 | 10B-v3`).
4. **Login anônimo desabilitado**:
   - `enable_anonymous_sign_ins = false` em `supabase/config.toml`.
   - Requisição `POST /auth/v1/signup` com `{}` retornou `{"code":422,"error_code":"anonymous_provider_disabled","msg":"Anonymous sign-ins are disabled"}`.

## Orientação para criação de usuário (uso pessoal)
- Não haverá tela de cadastro no app.
- Crie o usuário diretamente no **Supabase Dashboard → Authentication → Users → Add user → Create new user**.
- Marque a opção **Auto Confirm User** (usuário já confirmado) para evitar depender do limite baixo de e-mails do SMTP padrão do Supabase.
- No projeto remoto do Supabase, confirme também em **Authentication → Providers / Sign In** que a opção **Allow anonymous sign-ins** está desativada e em **API Settings** que **Automatically expose new tables** está desativado (ou mantenha o `revoke all ... from anon` nas migrações).
