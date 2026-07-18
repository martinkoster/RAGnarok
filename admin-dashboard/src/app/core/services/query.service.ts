import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { QueryRequest, QueryResponse } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class QueryService {

  private readonly base = '/api/ragnarok/api/query';

  constructor(private readonly http: HttpClient) {}

  query(request: QueryRequest): Observable<QueryResponse> {
    return this.http.post<QueryResponse>(this.base, request);
  }
}
