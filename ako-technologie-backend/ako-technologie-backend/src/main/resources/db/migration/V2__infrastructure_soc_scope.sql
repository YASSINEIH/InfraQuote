-- Scope columns are nullable: rows created by the legacy quote form have no technical scope.
ALTER TABLE devis
  ADD COLUMN quote_reference           VARCHAR(32),

  -- Network
  ADD COLUMN branch_count              INTEGER     CHECK (branch_count BETWEEN 1 AND 200),
  ADD COLUMN vlan_segmentation         BOOLEAN,
  ADD COLUMN vpn_tunnel_count          INTEGER     CHECK (vpn_tunnel_count BETWEEN 0 AND 500),
  ADD COLUMN firewall_tier             VARCHAR(16) CHECK (firewall_tier IN ('NONE','BASIC','NGFW','NGFW_HA')),
  ADD COLUMN managed_wifi              BOOLEAN,

  -- Systems
  ADD COLUMN linux_server_count        INTEGER     CHECK (linux_server_count BETWEEN 0 AND 1000),
  ADD COLUMN windows_server_count      INTEGER     CHECK (windows_server_count BETWEEN 0 AND 1000),
  ADD COLUMN active_directory_required BOOLEAN,
  ADD COLUMN virtualization_cluster    BOOLEAN,
  ADD COLUMN backup_tier               VARCHAR(16) CHECK (backup_tier IN ('NONE','STANDARD','OFFSITE','IMMUTABLE')),

  -- SOC / Security
  ADD COLUMN endpoint_count            INTEGER     CHECK (endpoint_count BETWEEN 0 AND 10000),
  ADD COLUMN siem_monitoring           BOOLEAN,
  ADD COLUMN log_retention_days        INTEGER     CHECK (log_retention_days BETWEEN 7 AND 1095),
  ADD COLUMN soc_sla                   VARCHAR(16) CHECK (soc_sla IN ('NONE','BUSINESS_HOURS','EXTENDED','H24')),
  ADD COLUMN vuln_scan_frequency       VARCHAR(16) CHECK (vuln_scan_frequency IN ('NONE','QUARTERLY','MONTHLY','WEEKLY')),

  -- Calculated outputs
  ADD COLUMN estimated_daily_log_gb    NUMERIC(12,2),
  ADD COLUMN estimated_man_days        NUMERIC(10,1),
  ADD COLUMN estimated_setup_cost      NUMERIC(14,2),
  ADD COLUMN estimated_monthly_soc_cost NUMERIC(14,2);

-- GREATEST stops lpad from truncating ids longer than 6 digits.
UPDATE devis
   SET quote_reference = 'AKO-' || to_char(created_at, 'YYYY') || '-'
                         || lpad(id::text, GREATEST(6, length(id::text)), '0');

ALTER TABLE devis ADD CONSTRAINT uq_devis_quote_reference UNIQUE (quote_reference);
