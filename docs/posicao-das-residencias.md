# Posição das residências (decisões de arquitetura)

Este documento registra as decisões definitivas para adicionar coordenadas GPS opcionais às residências no app **Mapa de Ruas** (`souzarte-linux/mapa-rua-android`), substituindo a abordagem anterior baseada em `mapped_houses` e Supabase Auth.

## Decisões

1. **Coordenadas na tabela `residences` (sem nova tabela):**
   - As coordenadas passam a ser colunas opcionais dentro de `public.residences` (`latitude`, `longitude`, `accuracy_meters`, `altitude_meters`, `location_provider`, `samples_count`, `location_captured_at`), em graus decimais (DD, WGS 84, `Double` no Kotlin / `double precision` no Postgres).
   - A tabela `mapped_houses` (etapa 1 anterior) foi removida do repositório porque exigia o papel `authenticated` e `auth.uid()`, incompatíveis com o app, e duplicaria o cadastro de residências.

2. **Offline e sincronização existentes (sem Room nem WorkManager):**
   - Mantém-se o `StreetStore` atual com `StateFlow`, DataStore, cache JSON (`streets_cache_v1.json`), fila persistida (`pending_ops_v1.json` / `PendingOp`), sincronização com mutex, monitor de rede, sync periódico e realtime.

3. **Autenticação e cliente Supabase existentes (sem Supabase Auth nem `supabase-kt`):**
   - Mantém-se o `SupabaseClient` próprio em Ktor (`SupabaseConfig`) com a chave publicável (`anon`) e login/cadastro por RPC (`login_user` / `register_user`).

4. **Captura de GPS e preservação de layout:**
   - A posição é opcional e nunca bloqueia o salvamento da residência.
   - O layout existente é mantido, com acréscimos mínimos e aditivos (faixa de status de GPS no formulário e botão "Mapa" nos cartões de residência).
