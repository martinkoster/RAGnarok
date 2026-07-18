import { Component, Inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatDialogModule, MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { DocumentService } from '../../core/services/document.service';

@Component({
  selector: 'app-upload-dialog',
  standalone: true,
  imports: [
    CommonModule,
    MatDialogModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
  ],
  template: `
    <h2 mat-dialog-title>Upload Document</h2>
    <mat-dialog-content>
      <div class="drop-zone"
           (dragover)="onDragOver($event)"
           (dragleave)="onDragLeave()"
           (drop)="onDrop($event)"
           (click)="fileInput.click()"
           [class.drag-over]="isDragOver">
        <mat-icon style="font-size: 48px; width: 48px; height: 48px; color: #9e9e9e">cloud_upload</mat-icon>
        <p>Drag &amp; drop a file here, or click to select</p>
        <p class="hint">Supported: PDF, DOCX, TXT, HTML and more</p>
        <input #fileInput type="file" hidden (change)="onFileSelected($event)">
      </div>

      <div class="selected-file" *ngIf="selectedFile">
        <mat-icon>description</mat-icon>
        <span>{{ selectedFile.name }} ({{ formatSize(selectedFile.size) }})</span>
      </div>

      <mat-progress-bar *ngIf="uploading" mode="indeterminate"></mat-progress-bar>

      <p class="error-msg" *ngIf="errorMsg">{{ errorMsg }}</p>
      <p class="success-msg" *ngIf="successMsg">{{ successMsg }}</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="uploaded">
        {{ uploaded ? 'Close' : 'Cancel' }}
      </button>
      <button mat-raised-button color="primary"
              [disabled]="!selectedFile || uploading || uploaded"
              (click)="upload()">
        Upload
      </button>
    </mat-dialog-actions>
  `,
  styles: [`
    .drop-zone {
      border: 2px dashed #bdbdbd;
      border-radius: 8px;
      padding: 40px 24px;
      text-align: center;
      cursor: pointer;
      transition: border-color 0.2s, background 0.2s;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
      min-width: 360px;
    }
    .drop-zone:hover, .drop-zone.drag-over {
      border-color: #3f51b5;
      background: #f3f4fc;
    }
    .hint { font-size: 12px; color: #9e9e9e; margin: 0; }
    .selected-file {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-top: 16px;
      padding: 8px 12px;
      background: #f5f5f5;
      border-radius: 4px;
    }
    .error-msg { color: #c62828; margin-top: 8px; }
    .success-msg { color: #2e7d32; margin-top: 8px; }
  `]
})
export class UploadDialogComponent {

  selectedFile: File | null = null;
  isDragOver = false;
  uploading = false;
  uploaded = false;
  errorMsg = '';
  successMsg = '';

  constructor(
    private readonly dialogRef: MatDialogRef<UploadDialogComponent>,
    private readonly documentService: DocumentService,
    @Inject(MAT_DIALOG_DATA) public data: unknown,
  ) {}

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.length) {
      this.selectedFile = input.files[0];
      this.errorMsg = '';
    }
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver = true;
  }

  onDragLeave(): void {
    this.isDragOver = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver = false;
    const file = event.dataTransfer?.files[0];
    if (file) {
      this.selectedFile = file;
      this.errorMsg = '';
    }
  }

  upload(): void {
    if (!this.selectedFile) return;
    this.uploading = true;
    this.errorMsg = '';
    this.documentService.uploadDocument(this.selectedFile).subscribe({
      next: res => {
        this.uploading = false;
        this.uploaded = true;
        this.successMsg = `Document ingested successfully (ID: ${res.documentId})`;
      },
      error: err => {
        this.uploading = false;
        this.errorMsg = err?.error?.message ?? 'Upload failed. Please try again.';
      }
    });
  }

  formatSize(bytes: number): string {
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  }
}
