import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DocumentEntity, DocumentStats, Page } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class DocumentService {

  private readonly base = '/api/ingestion/api/documents';

  constructor(private readonly http: HttpClient) {}

  listDocuments(search: string | null, page: number, size: number): Observable<Page<DocumentEntity>> {
    let params = new HttpParams()
      .set('page', page.toString())
      .set('size', size.toString());
    if (search && search.trim()) {
      params = params.set('search', search.trim());
    }
    return this.http.get<Page<DocumentEntity>>(this.base, { params });
  }

  getStats(): Observable<DocumentStats> {
    return this.http.get<DocumentStats>(`${this.base}/stats`);
  }

  uploadDocument(file: File): Observable<{ documentId: string; message: string }> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<{ documentId: string; message: string }>(this.base, formData);
  }

  deleteDocument(documentId: string): Observable<{ documentId: string; message: string }> {
    return this.http.delete<{ documentId: string; message: string }>(`${this.base}/${documentId}`);
  }
}
