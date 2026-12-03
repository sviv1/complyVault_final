import { Component, OnInit } from '@angular/core';
import { ViolationService } from '../../services/violation.service';
import { Violation, ViolationStatus } from '../../models/violation.model';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})



export class DashboardComponent implements OnInit {

  totalViolations = 0;
  flaggedCount = 0;
  reviewedCount = 0;
  openCount = 0;
  recentViolations: Violation[] = [];

  constructor(private violationService: ViolationService) { }

  ngOnInit(): void {
    this.loadDashboardData();
  }

  private loadDashboardData(): void {
    this.violationService.getAllViolations().subscribe(violations => {
      this.totalViolations = violations.length;
      this.flaggedCount = violations.filter(v => v.status === ViolationStatus.FLAGGED).length;
      this.reviewedCount = violations.filter(v => v.status === ViolationStatus.REVIEWED).length;
      this.openCount = violations.filter(v => v.status === ViolationStatus.OPEN).length;

      // Get recent violations (latest 3)
      this.recentViolations = violations
        .sort((a, b) => new Date(b.detectedAt).getTime() - new Date(a.detectedAt).getTime())
        .slice(0, 3);
    });
  }

  getStatusBadgeClass(status: ViolationStatus): string {
    switch (status) {
      case ViolationStatus.FLAGGED:
        return 'badge bg-danger';
      case ViolationStatus.REVIEWED:
        return 'badge bg-success';
      case ViolationStatus.OPEN:
        return 'badge bg-warning';
      default:
        return 'badge bg-secondary';
    }
  }
}
