import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, RouterOutlet } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatListModule } from '@angular/material/list';

interface NavItem {
  label: string;
  icon: string;
  route: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    RouterOutlet,
    MatToolbarModule,
    MatIconModule,
    MatButtonModule,
    MatSidenavModule,
    MatListModule,
  ],
  template: `
    <mat-sidenav-container class="sidenav-container">
      <mat-sidenav #sidenav mode="side" opened class="sidenav">
        <div class="sidenav-brand">
          <mat-icon>bolt</mat-icon>
          <span>RAGnarok</span>
        </div>
        <mat-nav-list>
          <a mat-list-item
             *ngFor="let item of navItems"
             [routerLink]="item.route"
             routerLinkActive="active-link"
             [routerLinkActiveOptions]="{ exact: item.route === '' }">
            <mat-icon matListItemIcon>{{ item.icon }}</mat-icon>
            <span matListItemTitle>{{ item.label }}</span>
          </a>
        </mat-nav-list>
      </mat-sidenav>

      <mat-sidenav-content>
        <mat-toolbar color="primary">
          <button mat-icon-button (click)="sidenav.toggle()">
            <mat-icon>menu</mat-icon>
          </button>
          <span class="toolbar-title">RAGnarok Admin</span>
          <span class="spacer"></span>
          <span class="toolbar-version">v1.0</span>
        </mat-toolbar>
        <router-outlet></router-outlet>
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: [`
    .sidenav-container {
      height: 100vh;
    }
    .sidenav {
      width: 220px;
      background: #1a237e;
      color: white;
    }
    .sidenav-brand {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 20px 16px;
      font-size: 20px;
      font-weight: 700;
      color: white;
      border-bottom: 1px solid rgba(255,255,255,0.15);
      margin-bottom: 8px;
    }
    .sidenav mat-nav-list a {
      color: rgba(255,255,255,0.85);
    }
    .sidenav mat-nav-list a:hover {
      background: rgba(255,255,255,0.1);
    }
    .sidenav mat-nav-list a.active-link {
      background: rgba(255,255,255,0.2);
      color: white;
      font-weight: 500;
    }
    .toolbar-title {
      margin-left: 8px;
      font-weight: 500;
    }
    .spacer { flex: 1; }
    .toolbar-version {
      font-size: 13px;
      opacity: 0.75;
    }
  `]
})
export class AppComponent {
  readonly navItems: NavItem[] = [
    { label: 'Dashboard', icon: 'dashboard', route: '' },
    { label: 'Documents', icon: 'folder', route: 'documents' },
    { label: 'Query Playground', icon: 'chat', route: 'query' },
  ];
}
