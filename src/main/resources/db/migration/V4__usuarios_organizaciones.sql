-- Preserve existing history. Legacy usernames are reserved, disabled until provisioned.
CREATE TABLE app_user (
    username varchar(100) PRIMARY KEY CHECK (length(trim(username)) > 0),
    password_hash varchar(100),
    enabled boolean NOT NULL DEFAULT false,
    role varchar(20) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER','ADMIN')),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (NOT enabled OR password_hash IS NOT NULL)
);
INSERT INTO app_user(username) SELECT DISTINCT owner_username FROM simulation;
ALTER TABLE simulation ADD CONSTRAINT fk_simulation_owner
    FOREIGN KEY(owner_username) REFERENCES app_user(username) ON DELETE RESTRICT ON UPDATE RESTRICT;

CREATE TABLE organization (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name varchar(160) NOT NULL CHECK(length(trim(name)) > 0),
    profile varchar(20) NOT NULL CHECK(profile IN ('INSTITUTION','COMPANY')),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE(id,profile)
);
CREATE TABLE organization_member (
    organization_id bigint NOT NULL REFERENCES organization(id) ON DELETE RESTRICT,
    username varchar(100) NOT NULL REFERENCES app_user(username) ON DELETE RESTRICT,
    role varchar(20) NOT NULL CHECK(role IN ('OWNER','MEMBER')),
    joined_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY(organization_id,username)
);
CREATE INDEX ix_membership_username ON organization_member(username,organization_id);
ALTER TABLE simulation ADD COLUMN organization_id bigint;
ALTER TABLE simulation ADD CONSTRAINT fk_simulation_membership
    FOREIGN KEY(organization_id,owner_username) REFERENCES organization_member(organization_id,username) ON DELETE RESTRICT;
ALTER TABLE simulation ADD CONSTRAINT fk_simulation_organization_profile
    FOREIGN KEY(organization_id,profile) REFERENCES organization(id,profile) ON DELETE RESTRICT;
CREATE INDEX ix_simulation_organization ON simulation(organization_id,created_at DESC,id DESC)
    WHERE organization_id IS NOT NULL;
