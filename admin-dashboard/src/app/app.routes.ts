import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./features/dashboard/dashboard.component')
      .then(m => m.DashboardComponent),
  },
  {
    path: 'documents',
    loadComponent: () => import('./features/documents/document-list.component')
      .then(m => m.DocumentListComponent),
  },
  {
    path: 'query',
    loadComponent: () => import('./features/query-playground/query-playground.component')
      .then(m => m.QueryPlaygroundComponent),
  },
  { path: '**', redirectTo: '' },
];
