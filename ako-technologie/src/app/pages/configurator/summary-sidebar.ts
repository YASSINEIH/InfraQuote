import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Preferences } from '../../core/preferences.service';
import { ScopeStore } from '../../core/scope.store';

@Component({
  selector: 'ako-summary-sidebar',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @let state = store.preview();
    @let e = state.estimate;
    <h2>{{ p.t('sum.title') }}</h2>
    <dl [class.stale]="state.status !== 'ready'">
      <div class="big">
        <dt>{{ p.t('sum.logs') }}</dt>
        <dd>{{ e ? p.format(e.estimatedDailyLogGb) : '…' }} <small>GB</small></dd>
      </div>
      <div>
        <dt>{{ p.t('sum.days') }}</dt>
        <dd>{{ e ? p.format(e.estimatedManDays) : '…' }} <small>{{ p.t('sum.daysUnit') }}</small></dd>
      </div>
      <div>
        <dt>{{ p.t('sum.setup') }}</dt>
        <dd>{{ e ? p.format(e.estimatedSetupCost) : '…' }} <small>{{ e?.currency }}</small></dd>
      </div>
      <div>
        <dt>{{ p.t('sum.monthly') }}</dt>
        <dd>{{ e ? p.format(e.estimatedMonthlySocCost) : '…' }} <small>{{ e?.currency }}</small></dd>
      </div>
    </dl>
    <p class="status" aria-live="polite">
      @switch (state.status) {
        @case ('loading') { {{ p.t('sum.loading') }} }
        @case ('invalid') { {{ p.t('sum.invalid') }} }
        @case ('error') {
          {{ p.t('sum.error') }}
          <button type="button" class="link" (click)="store.retryPreview()">{{ p.t('sum.retry') }}</button>
        }
      }
    </p>
    <p class="note">{{ p.t('sum.note') }}</p>
  `,
})
export class SummarySidebar {
  protected readonly p = inject(Preferences);
  protected readonly store = inject(ScopeStore);
}
