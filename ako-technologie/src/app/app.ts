import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Preferences } from './core/preferences.service';

@Component({
  selector: 'ako-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="bar">
      <a class="brand" routerLink="/">
        <img src="LOG.png" alt="" width="34" height="32" />
        <span dir="ltr">AKO Technologie</span>
      </a>
      <nav>
        <a routerLink="/" routerLinkActive="on" [routerLinkActiveOptions]="{ exact: true }">{{ p.t('nav.home') }}</a>
        <a routerLink="/scope" routerLinkActive="on">{{ p.t('nav.scope') }}</a>
        <button type="button" class="link" (click)="p.toggleLang()">{{ p.t('lang.switch') }}</button>
        <button type="button" class="link" (click)="p.toggleTheme()" [attr.aria-label]="p.t('theme.switch')">
          {{ p.theme() === 'dark' ? '☀' : '☾' }}
        </button>
      </nav>
    </header>
    <main><router-outlet /></main>
    <footer class="foot">
      <span>{{ p.t('footer.address') }}</span>
      <a href="tel:+212648252540" dir="ltr">+212 6 48 25 25 40</a>
      <a href="tel:+212610542028" dir="ltr">+212 6 10 54 20 28</a>
      <a href="tel:+212528262627" dir="ltr">+212 5 28 26 26 27</a>
      <a href="https://wa.me/212648252540" target="_blank" rel="noopener noreferrer">WhatsApp</a>
    </footer>
  `,
})
export class App {
  protected readonly p = inject(Preferences);
}
