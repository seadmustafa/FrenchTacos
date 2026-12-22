-- French Tacos: karta e besnikërisë. Të gjitha kohët ruhen si timestamptz (UTC).

create table customers (
    id                     uuid primary key,
    name                   varchar(60),
    email                  varchar(254),
    language               varchar(2)  not null,
    card_code              varchar(4)  not null unique,
    qr_token               varchar(32) not null unique,
    stamps                 smallint    not null default 0 check (stamps between 0 and 9),
    marketing_opt_in       boolean     not null default false,
    marketing_changed_at   timestamptz not null,
    terms_accepted_at      timestamptz not null,
    age_confirmed_at       timestamptz not null,
    created_at             timestamptz not null,
    last_activity_at       timestamptz not null,
    deletion_requested_at  timestamptz,
    erased_at              timestamptz,
    -- Një llogari e fshirë nuk mban asnjë të dhënë personale; një aktive i ka të dyja.
    constraint customers_erased_has_no_pii check (
        (erased_at is null and name is not null and email is not null)
        or (erased_at is not null and name is null and email is null)
    )
);
create unique index customers_email_uq on customers (lower(email)) where email is not null;
create index customers_deletion_idx on customers (deletion_requested_at)
    where deletion_requested_at is not null and erased_at is null;

-- Regjistrimi pret këtu derisa emaili të konfirmohet; klienti krijohet vetëm pas kodit të saktë.
create table login_codes (
    id           uuid primary key,
    email        varchar(254) not null,
    registration boolean      not null,
    name         varchar(60),
    language     varchar(2)   not null,
    marketing    boolean      not null default false,
    code_hash    varchar(100) not null,
    attempts     smallint     not null default 0,
    created_at   timestamptz  not null,
    expires_at   timestamptz  not null,
    closed_at    timestamptz
);
create index login_codes_email_idx on login_codes (email, created_at desc);

create table products (
    id         uuid primary key,
    name       varchar(60) not null,
    active     boolean     not null default true,
    sort_order integer     not null default 0
);
create unique index products_name_uq on products (lower(name));

create table staff (
    id              uuid primary key,
    name            varchar(60)  not null,
    pin_hash        varchar(100) not null,
    active          boolean      not null default true,
    failed_attempts smallint     not null default 0,
    locked_until    timestamptz
);
create unique index staff_name_uq on staff (lower(name));

create table owners (
    id            uuid primary key,
    name          varchar(60)  not null,
    email         varchar(254) not null,
    password_hash varchar(100) not null
);
create unique index owners_email_uq on owners (lower(email));

-- Vetëm telefonat e çiftuar nga pronari mund të shohin listën e stafit dhe të provojnë PIN.
create table registers (
    id                 uuid primary key,
    name               varchar(40) not null,
    pairing_code_hash  varchar(64) unique,
    pairing_expires_at timestamptz,
    paired_at          timestamptz
);
create unique index registers_name_uq on registers (lower(name));

-- Në databazë ruhet vetëm SHA-256 i tokenit, kurrë vetë tokeni.
create table sessions (
    id           uuid primary key,
    kind         varchar(10) not null,
    subject_id   uuid        not null,
    register_id  uuid references registers (id) on delete cascade,
    token_hash   varchar(64) not null unique,
    created_at   timestamptz not null,
    last_used_at timestamptz not null,
    expires_at   timestamptz not null
);
create index sessions_subject_idx on sessions (kind, subject_id);

create table visits (
    id           uuid primary key,
    request_id   uuid        not null unique,
    customer_id  uuid        not null references customers (id),
    product_id   uuid        not null references products (id),
    staff_id     uuid        not null references staff (id),
    register_id  uuid references registers (id) on delete set null,
    kind         varchar(10) not null,
    stamp_number smallint,
    created_at   timestamptz not null,
    voided_at    timestamptz,
    constraint visits_stamp_number check ((kind = 'STAMP') = (stamp_number is not null))
);
create index visits_customer_idx on visits (customer_id, created_at desc);
create index visits_created_idx on visits (created_at);

create table access_log (
    id          uuid primary key,
    actor       varchar(60) not null,
    action      varchar(30) not null,
    customer_id uuid references customers (id),
    amount      integer,
    created_at  timestamptz not null
);
create index access_log_created_idx on access_log (created_at desc);

insert into products (id, name, sort_order) values (gen_random_uuid(), 'Tjetër', 1000);
