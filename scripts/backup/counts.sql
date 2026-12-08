-- Contagens do manifesto: usado no backup (mesma transacao do pg_dump) e na conferencia da restauracao.
-- As tabelas sem dados no dump (D-034, D-040) ficam fora; a restauracao exige 0 linhas nelas.
SELECT tablename || '|' || (xpath('/row/c/text()', query_to_xml(format('select count(*) as c from %I.%I', schemaname, tablename), false, true, '')))[1]::text
  FROM pg_tables
 WHERE schemaname = 'public'
   AND tablename NOT LIKE 'telemetry\_points%'
   AND tablename NOT IN ('telemetry_nonces', 'train_events')
UNION ALL
SELECT 'ext:' || extname || '|1' FROM pg_extension
ORDER BY 1;
