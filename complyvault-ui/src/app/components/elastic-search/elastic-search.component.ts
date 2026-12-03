  import { Component } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';

type SearchType = 'keyword' | 'field' | 'timerange' | 'network' | 'team' | 'participant' | 'advanced';

interface Message {
  messageId: string;
  tenantId: string;
  network?: string;
  team?: string;
  sender?: string;
  subject?: string;
  body?: string;
  recipients?: string[];
  timestamp?: string;
}

interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number; // current page index (0-based)
}

@Component({
  selector: 'app-elasticsearch',
  templateUrl: './elastic-search.component.html',
  styleUrls: ['./elastic-search.component.css']
})
export class ElasticsearchComponent {
  // form state
  tenantId = '';
  searchType: SearchType = 'keyword';

  // common
  page = 0; // 0-based for server
  size = 20;
  sortBy = 'timestamp';
  sortAsc = false;

  // keyword
  keyword = '';
  exactMatch = false;

  // field
  field = '';
  value = '';

  // time range
  startDate?: string; // yyyy-MM-ddTHH:mm
  endDate?: string;

  // filters
  network = '';
  team = '';
  participantId = '';

  // state
  loading = false;
  error: string | null = null;
  results: Page<Message> | null = null;

  constructor(private http: HttpClient) {}

  search(goToPage?: number) {
    // normalize inputs (trim to avoid accidental spaces)
    this.tenantId = (this.tenantId || '').trim();
    this.keyword = (this.keyword || '').trim();
    this.field = (this.field || '').trim();
    this.value = (this.value || '').trim();
    this.network = (this.network || '').trim();
    this.team = (this.team || '').trim();
    this.participantId = (this.participantId || '').trim();

    if (!this.tenantId) {
      this.error = 'Tenant ID is required';
      return;
    }
    if (goToPage !== undefined) this.page = goToPage;

    this.loading = true;
    this.error = null;

    const base = `${environment.apiUrll}/api/search`;

    let request$;

    switch (this.searchType) {
      case 'keyword': {
        const params = new HttpParams()
          .set('keyword', this.keyword || '')
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/keyword/${encodeURIComponent(this.tenantId)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'field': {
        const params = new HttpParams()
          .set('value', this.value || '')
          .set('exactMatch', String(this.exactMatch))
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/field/${encodeURIComponent(this.tenantId)}/${encodeURIComponent(this.field)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'timerange': {
        const params = new HttpParams()
          .set('start', this.startDate ? new Date(this.startDate).toISOString() : '')
          .set('end', this.endDate ? new Date(this.endDate).toISOString() : '')
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/timerange/${encodeURIComponent(this.tenantId)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'network': {
        if (!this.network) {
          this.error = 'Please enter a network value (e.g., email).';
          this.loading = false;
          return;
        }
        const params = new HttpParams()
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/network/${encodeURIComponent(this.tenantId)}/${encodeURIComponent(this.network)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'team': {
        const params = new HttpParams()
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/team/${encodeURIComponent(this.tenantId)}/${encodeURIComponent(this.team)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'participant': {
        const params = new HttpParams()
          .set('page', this.page.toString())
          .set('size', this.size.toString());
        const url = `${base}/participant/${encodeURIComponent(this.tenantId)}/${encodeURIComponent(this.participantId)}`;
        console.log('GET', url, params.toString());
        request$ = this.http.get<Page<Message>>(url, { params });
        break;
      }
      case 'advanced':
      default: {
        // POST /api/search with SearchRequest body
        const body: any = {
          tenantId: this.tenantId,
          keyword: this.keyword || undefined,
          exactMatch: this.exactMatch,
          network: this.network || undefined,
          team: this.team || undefined,
          startDate: this.startDate ? new Date(this.startDate).toISOString() : undefined,
          endDate: this.endDate ? new Date(this.endDate).toISOString() : undefined,
          page: this.page,
          size: this.size,
          sortBy: this.sortBy,
          sortAsc: this.sortAsc
        };
        console.log('POST', base, body);
        request$ = this.http.post<Page<Message>>(base, body);
        break;
      }
    }

    request$.subscribe({
      next: (res) => {
        console.log('✅ Response received:', res); // <-- print full response
        this.results = res;
        this.loading = false;
      },
      error: (err) => {
        console.error('❌ Error response:', err); // <-- print error details
        this.error = err?.error?.message || 'Failed to fetch results';
        this.loading = false;
      }
    });


//     request$.subscribe({
//       next: (res) => {
//         this.results = res;
//         this.loading = false;
//       },
//       error: (err) => {
//         this.error = err?.error?.message || 'Failed to fetch results';
//         this.loading = false;
//       }
//     });
  }

  goToFirst() { if (this.results) this.search(0); }
  goToPrev() { if (this.results && this.page > 0) this.search(this.page - 1); }
  goToNext() { if (this.results && this.page < this.results.totalPages - 1) this.search(this.page + 1); }
  goToLast() { if (this.results) this.search(this.results.totalPages - 1); }
}
