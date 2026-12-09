-- Tabela principal. Coordenadas em graus decimais, WGS 84 (EPSG:4326).
create table public.mapped_houses (
  id                uuid primary key default gen_random_uuid(),  -- o app envia o próprio UUID (idempotência offline)
  user_id           uuid not null default auth.uid()
                      references auth.users (id) on delete cascade,
  house_number      text not null,
  house_feature     text,                 -- característica da residência (cor, portão, referência)
  owner_name        text,                 -- nome do proprietário (dado pessoal: tratar com cuidado)
  latitude          double precision not null,
  longitude         double precision not null,
  accuracy_meters   real,                 -- margem de erro estimada, em metros
  altitude_meters   double precision,     -- opcional, útil em ladeiras e escadarias
  location_provider text,                 -- ex.: fused, gps, network
  samples_count     smallint,             -- quantas leituras compuseram a coordenada
  captured_at       timestamptz not null, -- hora da coleta, medida no aparelho
  created_at        timestamptz not null default now(), -- hora em que o servidor recebeu

  constraint mapped_houses_house_number_len check (char_length(btrim(house_number)) between 1 and 20),
  constraint mapped_houses_feature_len      check (house_feature is null or char_length(house_feature) <= 300),
  constraint mapped_houses_owner_len        check (owner_name is null or char_length(owner_name) <= 120),
  constraint mapped_houses_lat_range        check (latitude  between -90  and 90),
  constraint mapped_houses_lng_range        check (longitude between -180 and 180),
  constraint mapped_houses_accuracy_pos     check (accuracy_meters is null or accuracy_meters >= 0)
);

-- Índice que atende as listagens do usuário e o filtro do RLS.
create index mapped_houses_user_captured_idx
  on public.mapped_houses (user_id, captured_at desc);

-- RLS: cada usuário enxerga e altera apenas os próprios registros.
alter table public.mapped_houses enable row level security;

create policy "mapped_houses_select_own" on public.mapped_houses
  for select to authenticated
  using ((select auth.uid()) = user_id);

create policy "mapped_houses_insert_own" on public.mapped_houses
  for insert to authenticated
  with check ((select auth.uid()) = user_id);

-- UPDATE exige USING e WITH CHECK (sem o segundo, dá para reatribuir user_id).
-- O upsert do app também depende de SELECT + UPDATE.
create policy "mapped_houses_update_own" on public.mapped_houses
  for update to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

create policy "mapped_houses_delete_own" on public.mapped_houses
  for delete to authenticated
  using ((select auth.uid()) = user_id);

-- Permissões de acesso à API: nada para anon.
revoke all on public.mapped_houses from anon;
grant select, insert, update, delete on public.mapped_houses to authenticated;
