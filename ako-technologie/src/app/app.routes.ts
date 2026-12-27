import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./pages/home').then((m) => m.Home) },
  {
    path: 'scope',
    loadComponent: () => import('./pages/configurator/configurator').then((m) => m.Configurator),
  },
  { path: '**', redirectTo: '' },
];
