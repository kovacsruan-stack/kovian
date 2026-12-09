create table if not exists kovi.domain_identity_nonces (
  nonce text primary key,
  service text not null,
  workspace_id uuid not null,
  user_id uuid not null,
  expires_at timestamptz not null,
  created_at timestamptz not null default now()
);

create index if not exists idx_domain_identity_nonces_expires_at
  on kovi.domain_identity_nonces (expires_at);

create or replace function kovi.cleanup_expired_domain_identity_nonces()
returns void
language sql
security definer
set search_path = kovi, public
as $$
  delete from kovi.domain_identity_nonces where expires_at <= now();
$$;
