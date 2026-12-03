import { Violation, ViolationStatus, FilterCriteria } from '../models/violation.model';
import { environment } from '../../environments/environment';
import { Injectable } from '@angular/core';
import { HttpClient, HttpParams, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError, of, forkJoin } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';

@Injectable({
  providedIn: 'root'
})
export class ViolationService {
  private baseUrl = `${environment.apiUrl}/violations`; // e.g., http://localhost:8080/api/violations

  constructor(private http: HttpClient) { }

  /**
   * Get all violations for a specific tenant (with optional status filter)
   * Matches: GET /api/violations/tenant/{tenantId}?status=FLAGGED
   */
  getViolations(criteria: FilterCriteria): Observable<Violation[]> {
    if (!criteria.tenantId) {
      return throwError(() => new Error('Tenant ID is required'));
    }

    let params = new HttpParams();

    // Add optional status filter
    if (criteria.status) {
      params = params.set('status', criteria.status);
    }

    return this.http.get<Violation[]>(`${this.baseUrl}/tenant/${criteria.tenantId}`, { params })
      .pipe(
        map(items => items.map(v => this.normalizeViolation(v))),
        catchError(this.handleError)
      );
  }

  /**
   * Get violations for a specific rule under a tenant
   * Matches: GET /api/violations/tenant/{tenantId}/rule/{ruleId}?status=FLAGGED
   */
  getViolationsByRule(tenantId: string, ruleId: string, status?: ViolationStatus | string): Observable<Violation[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', String(status));
    return this.http.get<Violation[]>(`${this.baseUrl}/tenant/${tenantId}/rule/${ruleId}`, { params })
      .pipe(
        map(items => items.map(v => this.normalizeViolation(v))),
        catchError(this.handleError)
      );
  }

  /**
   * Get violations for a specific network under a tenant
   * Matches: GET /api/violations/tenant/{tenantId}/network/{network}?status=FLAGGED
   */
  getViolationsByNetwork(tenantId: string, network: string, status?: ViolationStatus | string): Observable<Violation[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', String(status));
    return this.http.get<Violation[]>(`${this.baseUrl}/tenant/${tenantId}/network/${network}`, { params })
      .pipe(
        map(items => items.map(v => this.normalizeViolation(v))),
        catchError(this.handleError)
      );
  }

  /**
   * Get violations filtered by both rule and network under a tenant.
   * Preferred: GET /api/violations/tenant/{tenantId}/rule/{ruleId}/network/{network}?status=...
   * Fallback: fetch by rule and filter by network client-side.
   */
  getViolationsByRuleAndNetwork(
    tenantId: string,
    ruleId: string,
    network: string,
    status?: ViolationStatus | string
  ): Observable<Violation[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', String(status));

    return this.http.get<Violation[]>(`${this.baseUrl}/tenant/${tenantId}/rule/${ruleId}/network/${network}`, { params })
      .pipe(
        map(items => items.map(v => this.normalizeViolation(v))),
        // If the combined endpoint isn't available, fallback gracefully
        catchError(() => this.getViolationsByRule(tenantId, ruleId, status).pipe(
          map(vs => vs.filter(v => (v.network || '').toLowerCase() === network.toLowerCase()))
        ))
      );
  }

  /**
   * Get violations for a specific message under a tenant
   * Matches: GET /api/violations/tenant/{tenantId}/message/{messageId}
   */
  getViolationsByMessage(tenantId: string, messageId: string): Observable<Violation[]> {
    return this.http.get<Violation[]>(`${this.baseUrl}/tenant/${tenantId}/message/${messageId}`)
      .pipe(
        map(items => items.map(v => this.normalizeViolation(v))),
        catchError(this.handleError)
      );
  }

  /**
   * Mark a violation as reviewed
   * Matches: POST /api/violations/tenant/{tenantId}/{id}/review
   */
  markAsReviewed(tenantId: string, violationId: string): Observable<Violation> {
    return this.http.post<Violation>(`${this.baseUrl}/tenant/${tenantId}/${violationId}/review`, {})
      .pipe(
        map(v => this.normalizeViolation(v)),
        catchError(this.handleError)
      );
  }

  /**
   * Get unique tenant IDs - Since your API is tenant-scoped,
   * you'll need a separate endpoint for this or provide them from config
   */
  getTenantIds(): Observable<string[]> {
    // Fetch available tenant IDs from backend
    return this.http.get<string[]>(`${this.baseUrl}/tenants`)
      .pipe(catchError(this.handleError));
  }

  /**
   * Get rule IDs for a specific tenant - Prefer backend endpoint; fallback to derive from violations
   */
  getRuleIdsByTenant(tenantId: string): Observable<string[]> {
    // Try backend endpoint if available
    return this.http.get<string[]>(`${this.baseUrl}/tenant/${tenantId}/rules`).pipe(
      catchError(() =>
        // Fallback: derive from all violations for tenant
        this.getViolations({ tenantId, status: undefined }).pipe(
          map(violations => Array.from(new Set(violations.map(v => v.ruleId))))
        )
      )
    );
  }

  /**
   * Get all violations (you might need to call this for each known tenant)
   */
  getAllViolations(): Observable<Violation[]> {
    // Since your API is tenant-scoped, you'll need to either:
    // 1. Create a new endpoint that returns violations across all tenants
    // 2. Or call each tenant endpoint and combine results

    return this.getTenantIds().pipe(
      switchMap(tenantIds => {
        const violationRequests = tenantIds.map(tenantId =>
          this.getViolations({
            tenantId,
            status: undefined
          })
        );
        return forkJoin(violationRequests).pipe(
          map(results => results.flat()) // Combine all arrays into one
        );
      }),
      catchError(this.handleError)
    );
  }

  /**
   * Get violation statistics for a tenant
   */
  getViolationStats(tenantId: string): Observable<any> {
    return this.getViolations({
      tenantId,
      status: undefined
    }).pipe(
      map(violations => {
        const stats = {
          total: violations.length,
          flagged: violations.filter(v => v.status === ViolationStatus.FLAGGED).length,
          reviewed: violations.filter(v => v.status === ViolationStatus.REVIEWED).length,
          open: violations.filter(v => v.status === ViolationStatus.OPEN).length,
          byNetwork: this.groupBy(violations, 'network'),
          byRule: this.groupBy(violations, 'ruleId'),
          recent: violations.filter(v => {
            const dayAgo = new Date();
            dayAgo.setDate(dayAgo.getDate() - 1);
            return v.detectedAt > dayAgo;
          }).length
        };
        return stats;
      }),
      catchError(this.handleError)
    );
  }

  // Helper method to group violations by a property
  private groupBy(violations: Violation[], property: keyof Violation): { [key: string]: number } {
    return violations.reduce((acc, violation) => {
      const key = String(violation[property]);
      acc[key] = (acc[key] || 0) + 1;
      return acc;
    }, {} as { [key: string]: number });
  }

  // Private method to handle HTTP errors
  private handleError(error: HttpErrorResponse) {
    let errorMessage = 'An unknown error occurred';

    if (error.error instanceof ErrorEvent) {
      // Client-side error
      errorMessage = `Client Error: ${error.error.message}`;
    } else {
      // Server-side error
      switch (error.status) {
        case 400:
          errorMessage = 'Bad Request - Please check your input';
          break;
        case 401:
          errorMessage = 'Unauthorized - Please login again';
          break;
        case 403:
          errorMessage = 'Forbidden - You do not have permission';
          break;
        case 404:
          errorMessage = 'Not Found - The requested resource was not found';
          break;
        case 500:
          errorMessage = 'Internal Server Error - Please try again later';
          break;
        default:
          errorMessage = `Server Error: ${error.status} - ${error.message}`;
      }
    }

    console.error('ViolationService Error:', error);
    return throwError(() => new Error(errorMessage));
  }

  // Normalize backend DTO to our Violation model, tolerating snake_case or alternative keys
  private normalizeViolation(v: any): Violation {
    const detectedAtRaw = v?.detectedAt ?? v?.detected_at ?? v?.timestamp ?? v?.detectedTime;
    const statusRaw = v?.status ?? v?.violationStatus;

    return {
      id: v?.id ?? v?.violationId ?? v?.uuid,
      messageId: v?.messageId ?? v?.message_id ?? v?.msgId,
      tenantId: v?.tenantId ?? v?.tenant_id ?? v?.tenant,
      ruleId: v?.ruleId ?? v?.rule_id ?? v?.policyId,
      field: v?.field ?? v?.fieldName ?? v?.attribute,
      matchedSample: v?.matchedSample ?? v?.matched_sample ?? v?.sample ?? v?.match,
      description: v?.description ?? v?.details ?? v?.reason ?? '',
      network: v?.network ?? v?.channel ?? v?.platform ?? '',
      detectedAt: detectedAtRaw ? new Date(detectedAtRaw) : new Date(),
      status: statusRaw as ViolationStatus
    } as Violation;
  }
}
