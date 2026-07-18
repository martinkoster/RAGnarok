import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatDividerModule } from '@angular/material/divider';
import { HealthService } from '../../core/services/health.service';
import { DocumentService } from '../../core/services/document.service';
import { DocumentEntity, ServiceHealth } from '../../core/models/api.models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    MatCardModule,
    MatIconModule,
    MatButtonModule,
    MatProgressSpinnerModule,
    MatDividerModule,
  ],
  template: `
    <div class="page-content">
      <h2>System Overview</h2>

      <!-- Service Health -->
      <h3>Service Health</h3>
      <div class="health-grid" *ngIf="!healthLoading; else healthSpinner">
        <mat-card *ngFor="let svc of services" class="health-card">
          <mat-card-content>
            <div class="health-header">
              <mat-icon [class]="svc.status === 'UP' ? 'icon-up' : 'icon-down'">
                {{ svc.status === 'UP' ? 'check_circle' : 'error' }}
              </mat-icon>
              <span class="service-name">{{ svc.name }}</span>
            </div>
            <span [class]="'status-chip ' + svc.status.toLowerCase()">{{ svc.status }}</span>
          </mat-card-content>
        </mat-card>
      </div>
      <ng-template #healthSpinner>
        <mat-spinner diameter="40"></mat-spinner>
      </ng-template>

      <mat-divider style="margin: 24px 0"></mat-divider>

      <!-- Stats -->
      <h3>Statistics</h3>
      <div class="stats-grid">
        <mat-card class="stat-card">
          <mat-card-content>
            <div class="stat-value">{{ totalDocuments ?? '—' }}</div>
            <div class="stat-label">Indexed Documents</div>
          </mat-card-content>
        </mat-card>
      </div>

      <mat-divider style="margin: 24px 0"></mat-divider>

      <!-- Recent Documents -->
      <div class="section-header">
        <h3>Recent Documents</h3>
        <a mat-button color="primary" routerLink="/documents">View All</a>
      </div>
      <div *ngIf="!docsLoading; else docsSpinner">
        <mat-card *ngIf="recentDocs.length === 0" class="empty-card">
          <mat-card-content>No documents indexed yet.</mat-card-content>
        </mat-card>
        <mat-card *ngFor="let doc of recentDocs" class="doc-card">
          <mat-card-content>
            <div class="doc-header">
              <mat-icon>description</mat-icon>
              <span class="doc-name">{{ doc.filename }}</span>
              <span class="doc-meta">{{ doc.chunkCount }} chunks &middot; {{ formatSize(doc.fileSize) }}</span>
              <span [class]="'status-chip ' + doc.status.toLowerCase()">{{ doc.status }}</span>
            </div>
            <p class="summary-text" *ngIf="doc.summary?.trim()">{{ doc.summary }}</p>
          </mat-card-content>
        </mat-card>
      </div>
      <ng-template #docsSpinner>
        <mat-spinner diameter="40"></mat-spinner>
      </ng-template>
    </div>
  `,
  styles: [`
    .health-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }
    .health-card { cursor: default; }
    .health-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;
    }
    .service-name { font-weight: 500; }
    .icon-up { color: #2e7d32; }
    .icon-down { color: #c62828; }

    .stats-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }
    .stat-card { text-align: center; padding: 8px; }
    .stat-value { font-size: 36px; font-weight: 700; color: #3f51b5; }
    .stat-label { font-size: 14px; color: #757575; margin-top: 4px; }

    .section-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
    .section-header h3 { margin: 0; }

    .doc-card { margin-bottom: 8px; }
    .doc-header {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }
    .doc-name { font-weight: 500; flex: 1; }
    .doc-meta { font-size: 13px; color: #757575; }
    .empty-card { background: #fafafa; }
  `]
})
export class DashboardComponent implements OnInit {

  services: ServiceHealth[] = [];
  healthLoading = true;
  totalDocuments: number | null = null;
  recentDocs: DocumentEntity[] = [];
  docsLoading = true;

  constructor(
    private readonly healthService: HealthService,
    private readonly documentService: DocumentService,
  ) {}

  ngOnInit(): void {
    this.healthService.checkAll().subscribe({
      next: results => {
        this.services = results;
        this.healthLoading = false;
      },
      error: () => { this.healthLoading = false; }
    });

    this.documentService.getStats().subscribe({
      next: stats => { this.totalDocuments = stats.totalDocuments; }
    });

    this.documentService.listDocuments(null, 0, 5).subscribe({
      next: page => {
        this.recentDocs = page.content;
        this.docsLoading = false;
      },
      error: () => { this.docsLoading = false; }
    });
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }
}
