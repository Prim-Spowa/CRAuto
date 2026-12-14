create table client (
    id             bigserial primary key,
    name           varchar(120) not null unique,
    author_emails  varchar(500) not null,
    ticket_pattern varchar(200) not null default ''
);
create table client_repository (
    client_id bigint not null references client (id) on delete cascade,
    path      varchar(500) not null,
    primary key (client_id, path)
);
create table report (
    id        bigserial primary key,
    client_id bigint not null references client (id) on delete cascade,
    month     varchar(7) not null,
    status    varchar(10) not null,
    unique (client_id, month)
);
create table report_line (
    id          bigserial primary key,
    report_id   bigint not null references report (id) on delete cascade,
    work_date   date not null,
    ticket      varchar(80) not null,
    description varchar(500) not null,
    commits     integer not null,
    days        numeric(4, 2) not null,
    manual      boolean not null
);
