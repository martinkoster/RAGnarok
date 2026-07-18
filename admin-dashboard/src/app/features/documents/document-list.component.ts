import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatFabButton } from '@angular/material/button';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged, takeUntil } from 'rxjs/operators';
import { DocumentService } from '../../core/services/document.service';
import { DocumentEntity } from '../../core/models/api.models';
import { UploadDialogComponent } from './upload-dialog.component';
import { ConfirmDialogComponent } from './confirm-dialog.component';

@Component({
  selector: 'app-document-list',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatInputModule,
    MatFormFieldModule,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
    MatSnackBarModule,
    MatDialogModule,
    MatProgressSpinnerModule,
    MatChipsModule,
  ],
  template: `
    <div class="page-content">
      <div class="list-header">
        <h2>Indexed Documents</h2>
        <button mat-fab color="primary" (click)="openUpload()" matTooltip="Upload document">
          <mat-icon>add</mat-icon>
        </button>
      </div>

      <!-- Search -->
      <mat-form-field appearance="outline" class="search-field">
        <mat-label>Search by name or summary</mat-label>
        <input matInput [(ngModel)]="searchQuery" (ngModelChange)="onSearchChange($event)" placeholder="e.g. annual report">
        <mat-icon matSuffix>search</mat-icon>
        <button *ngIf="searchQuery" matSuffix mat-icon-button (click)="clearSearch()">
          <mat-icon>close</mat-icon>
        </button>
      </mat-form-field>

      <!-- Loading -->
      <div class="spinner-container" *ngIf="loading">
        <mat-spinner diameter="48"></mat-spinner>
      </div>

      <!-- Table -->
      <div class="table-container" *ngIf="!loading">
        <table mat-table [dataSource]="documents" class="mat-elevation-z2">

          <ng-container matColumnDef="filename">
            <th mat-header-cell *matHeaderCellDef>Filename</th>
            <td mat-cell *matCellDef="let doc">
              <div class="filename-cell">
                <mat-icon class="file-icon">description</mat-icon>
                <span>{{ doc.filename }}</span>
              </div>
            </td>
          </ng-container>

          <ng-container matColumnDef="summary">
            <th mat-header-cell *matHeaderCellDef>AI Summary</th>
            <td mat-cell *matCellDef="let doc">
              <span class="summary-text">{{ doc.summary?.trim() || 'No summary available' }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="fileSize">
            <th mat-header-cell *matHeaderCellDef>Size</th>
            <td mat-cell *matCellDef="let doc">{{ formatSize(doc.fileSize) }}</td>
          </ng-container>

          <ng-container matColumnDef="chunkCount">
            <th mat-header-cell *matHeaderCellDef>Chunks</th>
            <td mat-cell *matCellDef="let doc">{{ doc.chunkCount }}</td>
          </ng-container>

          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Status</th>
            <td mat-cell *matCellDef="let doc">
              <span [class]="'status-chip ' + doc.status.toLowerCase()">{{ doc.status }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="uploadTimestamp">
            <th mat-header-cell *matHeaderCellDef>Uploaded</th>
            <td mat-cell *matCellDef="let doc">{{ formatDate(doc.uploadTimestamp) }}</td>
          </ng-container>

          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef></th>
            <td mat-cell *matCellDef="let doc">
              <button mat-icon-button color="warn" (click)="confirmDelete(doc)" matTooltip="Delete document">
                <mat-icon>delete</mat-icon>
              </button>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>

          <tr class="mat-row" *matNoDataRow>
            <td class="mat-cell" colspan="7" style="text-align:center; padding: 32px">
              No documents found{{ searchQuery ? ' for "' + searchQuery + '"' : '' }}.
            </td>
          </tr>
        </table>

        <mat-paginator
          [length]="totalElements"
          [pageSize]="pageSize"
          [pageSizeOptions]="[10, 20, 50]"
          [pageIndex]="currentPage"
          (page)="onPageChange($event)"
          aria-label="Select page">
        </mat-paginator>
      </div>
    </div>
  `,
  styles: [`
    .list-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 16px;
    }
    .list-header h2 { margin: 0; }

    .search-field {
      width: 100%;
      margin-bottom: 16px;
    }

    .table-container { overflow-x: auto; }

    table { width: 100%; }

    table {
      table-layout: fixed;
    }

    /* Column widths tuned for 1920px */
    .mat-column-filename        { width: 220px; }
    .mat-column-summary         { width: auto; min-width: 280px; }
    .mat-column-fileSize        { width: 90px; }
    .mat-column-chunkCount      { width: 75px; }
    .mat-column-status          { width: 105px; }
    .mat-column-uploadTimestamp { width: 155px; }
    .mat-column-actions         { width: 56px; }

    .mat-column-filename td,
    .mat-column-filename th {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .filename-cell {
      display: flex;
      align-items: center;
      gap: 6px;
      overflow: hidden;
    }
    .filename-cell span {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .file-icon { flex-shrink: 0; color: #9e9e9e; font-size: 20px; width: 20px; height: 20px; }

    td.mat-column-summary {
      vertical-align: top;
      padding-top: 12px;
      padding-bottom: 12px;
    }

    .spinner-container {
      display: flex;
      justify-content: center;
      padding: 48px;
    }

    mat-paginator { border-top: 1px solid #e0e0e0; }
  `]
})
export class DocumentListComponent implements OnInit, OnDestroy {

  displayedColumns = ['filename', 'summary', 'fileSize', 'chunkCount', 'status', 'uploadTimestamp', 'actions'];
  documents: DocumentEntity[] = [];
  totalElements = 0;
  currentPage = 0;
  pageSize = 20;
  searchQuery = '';
  loading = false;

  private readonly searchSubject = new Subject<string>();
  private readonly destroy$ = new Subject<void>();

  constructor(
    private readonly documentService: DocumentService,
    private readonly dialog: MatDialog,
    private readonly snackBar: MatSnackBar,
  ) {}

  ngOnInit(): void {
    this.searchSubject.pipe(
      debounceTime(400),
      distinctUntilChanged(),
      takeUntil(this.destroy$),
    ).subscribe(() => {
      this.currentPage = 0;
      this.loadDocuments();
    });
    this.loadDocuments();
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  loadDocuments(): void {
    this.loading = true;
    this.documentService.listDocuments(this.searchQuery, this.currentPage, this.pageSize).subscribe({
      next: page => {
        this.documents = page.content;
        this.totalElements = page.totalElements;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Failed to load documents', 'Close', { duration: 3000 });
      }
    });
  }

  onSearchChange(value: string): void {
    this.searchSubject.next(value);
  }

  clearSearch(): void {
    this.searchQuery = '';
    this.currentPage = 0;
    this.loadDocuments();
  }

  onPageChange(event: PageEvent): void {
    this.currentPage = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadDocuments();
  }

  openUpload(): void {
    const ref = this.dialog.open(UploadDialogComponent, { width: '480px' });
    ref.afterClosed().subscribe(uploaded => {
      if (uploaded) {
        this.loadDocuments();
      }
    });
  }

  confirmDelete(doc: DocumentEntity): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Document',
        message: `Are you sure you want to delete "${doc.filename}"? This will remove all chunks from Qdrant and the database.`,
        confirmLabel: 'Delete',
      }
    });
    ref.afterClosed().subscribe(confirmed => {
      if (confirmed) {
        this.documentService.deleteDocument(doc.id).subscribe({
          next: () => {
            this.snackBar.open(`"${doc.filename}" deleted.`, 'Close', { duration: 3000 });
            this.loadDocuments();
          },
          error: () => {
            this.snackBar.open('Delete failed. Please try again.', 'Close', { duration: 3000 });
          }
        });
      }
    });
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }

  formatDate(ts: string): string {
    return new Date(ts).toLocaleDateString('en-GB', {
      day: '2-digit', month: 'short', year: 'numeric',
      hour: '2-digit', minute: '2-digit',
    });
  }
}
