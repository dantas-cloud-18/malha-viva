-- Auditoria de renovacao de sessao (S-017.2). Aditiva: nao altera nem apaga nada existente.
-- Sem IP e sem token: so o evento, o dispositivo quando o refresh e conhecido, o resultado e o horario.
-- Sem FK de proposito: o registro sobrevive a exclusao do dispositivo ate a rotina de retencao apaga-lo.
CREATE TABLE session_audit (
    audit_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event       TEXT NOT NULL CHECK (event IN ('REFRESH', 'RESTORE')),
    device_id   UUID,
    result      TEXT NOT NULL CHECK (result IN ('OK', 'FAIL')),
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX session_audit_time_idx ON session_audit (occurred_at);
