import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { forkJoin, Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { ServiceHealth } from '../models/api.models';

interface ActuatorHealth {
  status: string;
}

@Injectable({ providedIn: 'root' })
export class HealthService {

  private readonly services = [
    { name: 'Ingestion Service', url: '/api/ingestion/actuator/health' },
    { name: 'RAGnarok Service', url: '/api/ragnarok/actuator/health' },
    { name: 'LLM Service',      url: '/api/llm/actuator/health' },
    { name: 'Qdrant',           url: '/api/qdrant/' },
    { name: 'Ollama',           url: '/api/ollama/api/tags' },
  ];

  constructor(private readonly http: HttpClient) {}

  checkAll(): Observable<ServiceHealth[]> {
    const checks = this.services.map(svc =>
      this.http.get<ActuatorHealth>(svc.url).pipe(
        map(res => ({
          name: svc.name,
          url: svc.url,
          status: (res?.status === 'UP' ? 'UP' : 'UP') as 'UP' | 'DOWN' | 'UNKNOWN',
        })),
        catchError(() => of({
          name: svc.name,
          url: svc.url,
          status: 'DOWN' as const,
        }))
      )
    );
    return forkJoin(checks);
  }
}
