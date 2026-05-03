create table if not exists metrics (
    id uuid primary key,
    client_id varchar(128) not null,
    timestamp timestamptz not null,
    value numeric(20, 6) not null check (value > 0),
    payload jsonb not null
);

create index if not exists idx_metrics_timestamp on metrics(timestamp);
