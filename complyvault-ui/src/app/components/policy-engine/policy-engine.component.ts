import { Component, OnInit } from '@angular/core';
import { ViolationService } from '../../services/violation.service';
import { Violation, ViolationStatus, FilterCriteria } from '../../models/violation.model';

@Component({
  selector: 'app-policy-engine',
  templateUrl: './policy-engine.component.html',
  styleUrls: ['./policy-engine.component.css']
})
export class PolicyEngineComponent implements OnInit {

  tenantIds: string[] = [];
  ruleIds: string[] = [];
  violations: Violation[] = [];
  // Diagnostics
  lastRequestUrl: string = '';
  lastRequestParams: Record<string, any> | null = null;
  lastResultCount: number = 0;
  showDebug: boolean = false;

  // Filter form data
  selectedTenantId = '';
  selectedRuleId = '';
  selectedStatus: ViolationStatus | string = ViolationStatus.FLAGGED;
  selectedNetwork = '';

  // UI state
  loading = false;
  hasSearched = false;
  error: string | null = null;
  loadingTenants = false;
  loadingRules = false;
  // Modal: message violations state
  modalMessageId: string = '';
  messageError: string | null = null;
  loadingMessageViolations = false;
  messageViolations: Violation[] = [];

  // Available options
  availableStatuses = ['ALL', ViolationStatus.FLAGGED, ViolationStatus.REVIEWED];
  availableNetworks = ['email', 'slack', 'teams']; // Add your networks
  tenantSearchTerm: string = '';
  showTenantDropdown = false;
  filteredTenantIds: string[] = [];
  tenantsPageSize = 20;
  tenantsVisibleCount = 20;
  hasMoreTenants = false;

  constructor(private violationService: ViolationService) { }

  ngOnInit(): void {
    this.loadTenantIds();
  }

  // Template convenience getters for legacy bindings
  get isLoading(): boolean { return this.loading; }
  get canSearch(): boolean { return !!this.selectedTenantId; }

  private loadTenantIds(): void {
    this.loadingTenants = true;
    this.error = null;

    this.violationService.getTenantIds().subscribe({
      next: (tenantIds) => {
        this.tenantIds = tenantIds;
        // Initialize filtered list and pagination state
        this.tenantsVisibleCount = this.tenantsPageSize;
        this.filteredTenantIds = this.tenantIds.slice(0, this.tenantsVisibleCount);
        this.hasMoreTenants = this.tenantIds.length > this.filteredTenantIds.length;
        this.loadingTenants = false;
      },
      error: (error) => {
        console.error('Error loading tenant IDs:', error);
        this.error = 'Failed to load tenant IDs: ' + error.message;
        this.loadingTenants = false;
      }
    });
  }

  // Tenant dropdown search handlers used in the template
  onTenantSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value || '';
    this.tenantSearchTerm = value;
    this.filterTenantIds();
  }

  private filterTenantIds(): void {
    const term = this.tenantSearchTerm.trim().toLowerCase();
    const list = term ? this.tenantIds.filter(t => t.toLowerCase().includes(term)) : this.tenantIds;
    this.tenantsVisibleCount = this.tenantsPageSize;
    this.filteredTenantIds = list.slice(0, this.tenantsVisibleCount);
    this.hasMoreTenants = list.length > this.filteredTenantIds.length;
  }

  onTenantDropdownBlur(): void {
    // Delay closing to allow click events to register
    setTimeout(() => {
      this.showTenantDropdown = false;
    }, 150);
  }

  loadMoreTenants(): void {
    const term = this.tenantSearchTerm.trim().toLowerCase();
    const list = term ? this.tenantIds.filter(t => t.toLowerCase().includes(term)) : this.tenantIds;
    this.tenantsVisibleCount += this.tenantsPageSize;
    this.filteredTenantIds = list.slice(0, this.tenantsVisibleCount);
    this.hasMoreTenants = list.length > this.filteredTenantIds.length;
  }

  selectTenant(tenantId: string): void {
    this.selectedTenantId = tenantId;
    this.tenantSearchTerm = tenantId;
    this.showTenantDropdown = false;
    this.onTenantChange();
  }

  clearTenantSelection(): void {
    this.selectedTenantId = '';
    this.tenantSearchTerm = '';
    this.ruleIds = [];
    this.filteredTenantIds = this.tenantIds.slice(0, this.tenantsPageSize);
    this.hasMoreTenants = this.tenantIds.length > this.filteredTenantIds.length;
    this.violations = [];
    this.hasSearched = false;
    this.error = null;
  }

  trackByTenant(index: number, item: string): string { return item; }

  onTenantChange(): void {
    // Clear previous selections
    this.selectedRuleId = '';
    this.selectedStatus = ViolationStatus.FLAGGED; // keep status fixed to FLAGGED
    this.selectedNetwork = '';
    this.ruleIds = [];
    this.violations = [];
    this.hasSearched = false;
    this.error = null;

    if (this.selectedTenantId) {
      this.loadingRules = true;

      // Load rule IDs for selected tenant
      this.violationService.getRuleIdsByTenant(this.selectedTenantId).subscribe({
        next: (ruleIds) => {
          this.ruleIds = ruleIds;
          this.loadingRules = false;
        },
        error: (error) => {
          console.error('Error loading rule IDs:', error);
          this.error = 'Failed to load rule IDs: ' + error.message;
          this.loadingRules = false;
        }
      });

      // Automatically load violations for the selected tenant
      this.onSearch();
    }
  }

  onSearch(): void {
    if (!this.selectedTenantId) {
      this.error = 'Please select a Tenant ID first';
      return;
    }

    this.loading = true;
    this.error = null;

    const statusParam = this.getStatusParam();

    // If both rule ID and network are selected, prefer combined endpoint with optional status
    if (this.selectedRuleId && this.selectedNetwork) {
      this.lastRequestUrl = `/violations/tenant/${this.selectedTenantId}/rule/${this.selectedRuleId}/network/${this.selectedNetwork}`;
      this.lastRequestParams = { status: statusParam };
      this.violationService
        .getViolationsByRuleAndNetwork(this.selectedTenantId, this.selectedRuleId, this.selectedNetwork, statusParam)
        .subscribe({
          next: (violations) => {
            this.violations = violations;
            this.lastResultCount = this.violations.length;
            // Apply client-side status filter only as a safeguard if backend ignored it
            this.applyStatusFilter();
            this.finishSearch();
          },
          error: (error) => this.handleSearchError(error)
        });
    }
    // If only rule ID is selected
    else if (this.selectedRuleId) {
      this.lastRequestUrl = `/violations/tenant/${this.selectedTenantId}/rule/${this.selectedRuleId}`;
      this.lastRequestParams = { status: statusParam };
      this.violationService
        .getViolationsByRule(this.selectedTenantId, this.selectedRuleId, statusParam)
        .subscribe({
          next: (violations) => {
            this.violations = violations;
            this.lastResultCount = this.violations.length;
            this.applyStatusFilter();
            this.finishSearch();
          },
          error: (error) => this.handleSearchError(error)
        });
    }
    // If only network is selected
    else if (this.selectedNetwork) {
      this.lastRequestUrl = `/violations/tenant/${this.selectedTenantId}/network/${this.selectedNetwork}`;
      this.lastRequestParams = { status: statusParam };
      this.violationService
        .getViolationsByNetwork(this.selectedTenantId, this.selectedNetwork, statusParam)
        .subscribe({
          next: (violations) => {
            this.violations = violations;
            this.lastResultCount = this.violations.length;
            this.applyStatusFilter();
            this.finishSearch();
          },
          error: (error) => this.handleSearchError(error)
        });
    }
    // Default: get all violations for tenant
    else {
      const criteria: FilterCriteria = {
        tenantId: this.selectedTenantId,
        status: statusParam
      };

      this.lastRequestUrl = `/violations/tenant/${this.selectedTenantId}`;
      this.lastRequestParams = { status: statusParam };
      this.violationService.getViolations(criteria).subscribe({
        next: (violations) => {
          this.violations = violations;
          this.lastResultCount = this.violations.length;
          this.finishSearch();
        },
        error: (error) => this.handleSearchError(error)
      });
    }
  }

  private getStatusParam(): string | undefined {
    return this.selectedStatus && this.selectedStatus !== 'ALL' ? String(this.selectedStatus) : undefined;
  }

  private applyStatusFilter(): void {
    if (this.selectedStatus && this.selectedStatus !== 'ALL') {
      this.violations = this.violations.filter(v =>
        v.status === this.selectedStatus
      );
    }
  }

  private finishSearch(): void {
    this.hasSearched = true;
    this.loading = false;

    if (this.violations.length === 0) {
      const parts: string[] = [];
      if (this.selectedTenantId) parts.push(`tenant \\"${this.selectedTenantId}\\"`);
      if (this.selectedRuleId) parts.push(`policy \\"${this.selectedRuleId}\\"`);
      if (this.selectedStatus) parts.push(`status \\"${this.selectedStatus}\\"`);
      if (this.selectedNetwork) parts.push(`network \\"${this.selectedNetwork}\\"`);
      const hint = parts.length ? ` for ${parts.join(' | ')}` : '';
      this.error = `No violations found${hint}. Try clearing filters or verify the Tenant ID.`;
    }
  }

  private handleSearchError(error: any): void {
    console.error('Error loading violations:', error);
    this.error = 'Failed to load violations: ' + error.message;
    this.loading = false;
    this.hasSearched = true;
  }

  onClearFilters(): void {
    this.selectedTenantId = '';
    this.selectedRuleId = '';
    this.selectedStatus = ViolationStatus.FLAGGED; // keep status fixed to FLAGGED
    this.selectedNetwork = '';
    this.ruleIds = [];
    this.violations = [];
    this.hasSearched = false;
    this.error = null;
  }

  // Method to mark violation as reviewed (using your backend endpoint)
  markAsReviewed(violationId: string): void {
    if (!this.selectedTenantId) {
      this.error = 'Tenant ID is required to update violation';
      return;
    }

    this.violationService.markAsReviewed(this.selectedTenantId, violationId).subscribe({
      next: (updatedViolation) => {
        // Update the violation in the local array
        const index = this.violations.findIndex(v => v.id === violationId);
        if (index !== -1) {
          this.violations[index] = updatedViolation;
        }
      },
      error: (error) => {
        console.error('Error marking violation as reviewed:', error);
        this.error = 'Failed to update violation: ' + error.message;
      }
    });
  }

  // Search by specific message ID
  searchByMessageId(messageId: string): void {
    if (!this.selectedTenantId) {
      this.error = 'Please select a Tenant ID first';
      return;
    }

    // Populate modal-specific state without blocking the main list UI
    this.modalMessageId = messageId;
    this.messageError = null;
    this.loadingMessageViolations = true;

    this.violationService.getViolationsByMessage(this.selectedTenantId, messageId).subscribe({
      next: (violations) => {
        this.messageViolations = violations;
        this.loadingMessageViolations = false;
        if (violations.length === 0) {
          this.messageError = `No violations found for message ID: ${messageId}`;
        }
      },
      error: (error) => {
        console.error('Error loading violations by message:', error);
        this.messageError = 'Failed to load violations: ' + error.message;
        this.loadingMessageViolations = false;
      }
    });
  }

  // Refresh data
  onRefresh(): void {
    if (this.hasSearched && this.selectedTenantId) {
      this.onSearch();
    } else {
      this.loadTenantIds();
    }
  }

  getStatusBadgeClass(status: ViolationStatus): string {
    switch (status) {
      case ViolationStatus.FLAGGED:
        return 'badge bg-danger';
      case ViolationStatus.REVIEWED:
        return 'badge bg-success';
      case ViolationStatus.OPEN:
        return 'badge bg-warning text-dark';
      default:
        return 'badge bg-secondary';
    }
  }

  getNetworkBadgeClass(network: string): string {
    switch (network.toLowerCase()) {
      case 'email':
        return 'badge bg-info';
      case 'slack':
        return 'badge bg-warning text-dark';
      case 'teams':
        return 'badge bg-primary';
      default:
        return 'badge bg-secondary';
    }
  }

  truncateText(text: string, maxLength: number = 50): string {
    if (text.length <= maxLength) return text;
    return text.substring(0, maxLength) + '...';
  }

  // Utility method to format date
  selectedViolation: Violation | null = null;
  formatDate(date: Date): string {
    return new Intl.DateTimeFormat('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    }).format(date);
  }
}
