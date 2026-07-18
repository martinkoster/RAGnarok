import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatInputModule } from '@angular/material/input';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatDividerModule } from '@angular/material/divider';
import { QueryService } from '../../core/services/query.service';
import { QueryResponse, DocumentChunk } from '../../core/models/api.models';

@Component({
  selector: 'app-query-playground',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatInputModule,
    MatFormFieldModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatProgressSpinnerModule,
    MatExpansionModule,
    MatDividerModule,
  ],
  template: `
    <div class="page-content">
      <h2>Query Playground</h2>
      <p class="subtitle">
        Test RAG queries against your indexed documents. The system retrieves relevant chunks
        and uses the LLM to generate an answer.
      </p>

      <!-- Query input -->
      <mat-form-field appearance="outline" class="query-field">
        <mat-label>Your question</mat-label>
        <textarea matInput
                  [(ngModel)]="question"
                  rows="4"
                  placeholder="e.g. What are the main findings of the annual report?"
                  (keydown.ctrl.enter)="submit()">
        </textarea>
        <mat-hint>Press Ctrl+Enter to submit</mat-hint>
      </mat-form-field>

      <div class="action-row">
        <button mat-raised-button color="primary"
                [disabled]="!question.trim() || loading"
                (click)="submit()">
          <mat-icon>send</mat-icon>
          Ask
        </button>
        <button mat-button (click)="clear()" [disabled]="loading">
          <mat-icon>clear</mat-icon>
          Clear
        </button>
      </div>

      <!-- Loading -->
      <div class="spinner-container" *ngIf="loading">
        <mat-spinner diameter="48"></mat-spinner>
        <p>Searching documents and generating answer…</p>
      </div>

      <!-- Error -->
      <mat-card class="error-card" *ngIf="errorMsg">
        <mat-card-content>
          <mat-icon color="warn">error</mat-icon>
          {{ errorMsg }}
        </mat-card-content>
      </mat-card>

      <!-- Result -->
      <div *ngIf="response && !loading">
        <mat-card class="answer-card">
          <mat-card-header>
            <mat-icon mat-card-avatar>smart_toy</mat-icon>
            <mat-card-title>Answer</mat-card-title>
            <mat-card-subtitle>Q: {{ response.question }}</mat-card-subtitle>
          </mat-card-header>
          <mat-card-content>
            <p class="answer-text">{{ response.answer }}</p>
          </mat-card-content>
        </mat-card>

        <mat-expansion-panel class="chunks-panel" *ngIf="response.relevantChunks?.length">
          <mat-expansion-panel-header>
            <mat-panel-title>
              <mat-icon>layers</mat-icon>
              &nbsp;Retrieved Chunks ({{ response.relevantChunks.length }})
            </mat-panel-title>
            <mat-panel-description>Source passages used to generate the answer</mat-panel-description>
          </mat-expansion-panel-header>

          <div *ngFor="let chunk of response.relevantChunks; let i = index">
            <mat-divider *ngIf="i > 0"></mat-divider>
            <div class="chunk-item">
              <div class="chunk-meta">
                <mat-icon>description</mat-icon>
                <span class="chunk-doc">{{ chunk.documentName }}</span>
                <span class="chunk-index">Chunk #{{ chunk.index }}</span>
              </div>
              <p class="chunk-content">{{ chunk.content }}</p>
            </div>
          </div>
        </mat-expansion-panel>
      </div>
    </div>
  `,
  styles: [`
    .subtitle {
      color: #616161;
      margin-bottom: 24px;
    }
    .query-field {
      width: 100%;
      margin-bottom: 16px;
    }
    .action-row {
      display: flex;
      gap: 12px;
      margin-bottom: 24px;
    }
    .spinner-container {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 16px;
      padding: 32px;
      color: #757575;
    }
    .error-card {
      background: #fff3f3;
      margin-bottom: 16px;
    }
    .error-card mat-card-content {
      display: flex;
      align-items: center;
      gap: 8px;
      color: #c62828;
    }
    .answer-card {
      margin-bottom: 16px;
    }
    .answer-text {
      white-space: pre-wrap;
      line-height: 1.6;
    }
    .chunks-panel {
      margin-bottom: 24px;
    }
    .chunk-item {
      padding: 16px 0;
    }
    .chunk-meta {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;
    }
    .chunk-doc { font-weight: 500; }
    .chunk-index { font-size: 12px; color: #9e9e9e; }
    .chunk-content {
      font-size: 14px;
      color: #424242;
      background: #f9f9f9;
      padding: 12px;
      border-radius: 4px;
      border-left: 3px solid #3f51b5;
      margin: 0;
      white-space: pre-wrap;
    }
  `]
})
export class QueryPlaygroundComponent {

  question = '';
  loading = false;
  errorMsg = '';
  response: QueryResponse | null = null;

  constructor(private readonly queryService: QueryService) {}

  submit(): void {
    if (!this.question.trim()) return;
    this.loading = true;
    this.errorMsg = '';
    this.response = null;
    this.queryService.query({ question: this.question.trim() }).subscribe({
      next: res => {
        this.response = res;
        this.loading = false;
      },
      error: err => {
        this.loading = false;
        this.errorMsg = err?.error?.message ?? 'Query failed. Is the RAGnarok service running?';
      }
    });
  }

  clear(): void {
    this.question = '';
    this.response = null;
    this.errorMsg = '';
  }
}
