/** One definition per scope field, shared by the form, the steps and the review screen. */
export interface Field {
  key: string;
  kind: 'number' | 'toggle' | 'choice';
  initial: number | boolean | string;
  min?: number;
  max?: number;
  options?: readonly (string | number)[];
}

export type SectionKey = 'network' | 'systems' | 'security';

const num = (key: string, initial: number, min: number, max: number): Field =>
  ({ key, kind: 'number', initial, min, max });
const toggle = (key: string): Field => ({ key, kind: 'toggle', initial: false });
const choice = (key: string, initial: string | number, options: readonly (string | number)[]): Field =>
  ({ key, kind: 'choice', initial, options });

export const SECTIONS: Record<SectionKey, readonly Field[]> = {
  network: [
    num('branchCount', 1, 1, 200),
    num('vpnTunnelCount', 0, 0, 500),
    choice('firewallTier', 'NGFW', ['NONE', 'BASIC', 'NGFW', 'NGFW_HA']),
    toggle('vlanSegmentation'),
    toggle('managedWifi'),
  ],
  systems: [
    num('linuxServerCount', 0, 0, 1000),
    num('windowsServerCount', 1, 0, 1000),
    choice('backupTier', 'STANDARD', ['NONE', 'STANDARD', 'OFFSITE', 'IMMUTABLE']),
    toggle('activeDirectoryRequired'),
    toggle('virtualizationCluster'),
  ],
  security: [
    num('endpointCount', 10, 0, 10000),
    toggle('siemMonitoring'),
    choice('logRetentionDays', 90, [30, 90, 180, 365]),
    choice('socSla', 'NONE', ['NONE', 'BUSINESS_HOURS', 'EXTENDED', 'H24']),
    choice('vulnScanFrequency', 'QUARTERLY', ['NONE', 'QUARTERLY', 'MONTHLY', 'WEEKLY']),
  ],
};

export const SECTION_KEYS: readonly SectionKey[] = ['network', 'systems', 'security'];
