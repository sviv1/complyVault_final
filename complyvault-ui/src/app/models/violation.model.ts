export interface Violation {
  id: string;
  messageId: string;
  tenantId: string;
  ruleId: string;
  field: string;
  matchedSample: string;
  description: string;
  network: string;
  detectedAt: Date;
  status: ViolationStatus;
}

export enum ViolationStatus {
  FLAGGED = 'FLAGGED',
  REVIEWED = 'REVIEWED',
  OPEN = 'OPEN'
}

export interface FilterCriteria {
  status: any;
  tenantId: string;
  ruleId?: string;
}
