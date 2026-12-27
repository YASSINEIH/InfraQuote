/** Mirrors the Spring DTOs. Keep in sync with the backend enums and validation bounds. */
export type FirewallTier = 'NONE' | 'BASIC' | 'NGFW' | 'NGFW_HA';
export type BackupTier = 'NONE' | 'STANDARD' | 'OFFSITE' | 'IMMUTABLE';
export type SocSla = 'NONE' | 'BUSINESS_HOURS' | 'EXTENDED' | 'H24';
export type VulnScanFrequency = 'NONE' | 'QUARTERLY' | 'MONTHLY' | 'WEEKLY';
export type NiveauUrgence = 'faible' | 'normale' | 'elevee' | 'critique';
export type Language = 'fr' | 'ar';

export interface NetworkScope {
  branchCount: number;
  vlanSegmentation: boolean;
  vpnTunnelCount: number;
  firewallTier: FirewallTier;
  managedWifi: boolean;
}

export interface SystemsScope {
  linuxServerCount: number;
  windowsServerCount: number;
  activeDirectoryRequired: boolean;
  virtualizationCluster: boolean;
  backupTier: BackupTier;
}

export interface SecurityScope {
  endpointCount: number;
  siemMonitoring: boolean;
  logRetentionDays: number;
  socSla: SocSla;
  vulnScanFrequency: VulnScanFrequency;
}

export interface Scope {
  network: NetworkScope;
  systems: SystemsScope;
  security: SecurityScope;
}

export interface Contact {
  prenom: string;
  nom: string;
  email: string;
  entreprise: string;
  localisation: string;
  description: string;
  niveauUrgence: NiveauUrgence;
}

export interface DevisRequest extends Scope, Contact {
  services: string[];
  lang: Language;
  website: string;
}

export interface SizingPreview {
  success: boolean;
  currency: string;
  estimatedDailyLogGb: number;
  estimatedManDays: number;
  estimatedSetupCost: number;
  estimatedMonthlySocCost: number;
}

export interface DevisResponse {
  success: boolean;
  message: string;
  id: number | null;
  quoteReference: string | null;
}

export interface ApiError {
  success: false;
  message: string;
  errors?: Record<string, string>;
  /** Present on unexpected server errors; the same id is in the backend log. */
  errorId?: string;
}
