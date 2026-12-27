import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Preferences } from '../core/preferences.service';
import { SECTION_KEYS } from '../core/fields';

@Component({
  selector: 'ako-home',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="hero">
      <div>
        <h1>{{ p.t('home.h1') }}</h1>
        <p class="lead">{{ p.t('home.lead') }}</p>
        <a class="btn primary" routerLink="/scope">{{ p.t('home.cta') }}</a>
      </div>
      <ol class="trunk layers">
        @for (key of layers; track key) {
          <li>
            <h2>{{ p.t('layer.' + key) }}</h2>
            <p>{{ p.t('layer.' + key + '.text') }}</p>
          </li>
        }
      </ol>
    </div>
  `,
})
export class Home {
  protected readonly p = inject(Preferences);
  protected readonly layers = SECTION_KEYS;
}
