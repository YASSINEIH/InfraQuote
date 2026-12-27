import { HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectionStrategy, Component, ElementRef, Injector, afterNextRender, computed, inject,
  signal, viewChild,
} from '@angular/core';
import { AbstractControl, FormControl, ReactiveFormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ApiError, NiveauUrgence } from '../../core/devis.models';
import { DevisService } from '../../core/devis.service';
import { Field, SECTIONS, SECTION_KEYS, SectionKey } from '../../core/fields';
import { Preferences } from '../../core/preferences.service';
import { ScopeStore } from '../../core/scope.store';
import { SummarySidebar } from './summary-sidebar';

const REVIEW = SECTION_KEYS.length;

@Component({
  selector: 'ako-configurator',
  imports: [ReactiveFormsModule, SummarySidebar],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './configurator.html',
})
export class Configurator {
  protected readonly p = inject(Preferences);
  protected readonly store = inject(ScopeStore);
  private readonly api = inject(DevisService);
  private readonly injector = inject(Injector);
  private readonly heading = viewChild<ElementRef<HTMLElement>>('heading');

  protected readonly sections = SECTIONS;
  protected readonly sectionKeys = SECTION_KEYS;
  protected readonly steps = [...SECTION_KEYS, 'review'];
  protected readonly review = REVIEW;
  protected readonly textFields = ['prenom', 'nom', 'email', 'entreprise', 'localisation'];
  protected readonly urgencies: NiveauUrgence[] = ['faible', 'normale', 'elevee', 'critique'];
  /** Honeypot: hidden from people, filled in by bots. */
  protected readonly website = new FormControl('', { nonNullable: true });

  readonly step = signal(0);
  readonly submitting = signal(false);
  readonly failure = signal('');
  /** Technical detail shown under the message, e.g. "HTTP 403" or an incident reference. */
  readonly failureDetail = signal('');
  /** Set once the request is accepted. */
  readonly reference = signal<string | null>(null);
  /** A one-item list, so that @for rebuilds the form group when the section changes. */
  protected readonly activeSection = computed(() => SECTION_KEYS.slice(this.step(), this.step() + 1));

  next(): void {
    const group = this.store.form.controls[SECTION_KEYS[this.step()]];
    if (group.invalid) {
      group.markAllAsTouched();
      return;
    }
    this.show(this.step() + 1);
  }

  /** Going back is always allowed; going forward requires the earlier sections to be valid. */
  goTo(index: number): void {
    const blocked = SECTION_KEYS.slice(0, index).some((k) => this.store.form.controls[k].invalid);
    if (index < this.step() || !blocked) this.show(index);
  }

  onSubmit(): void {
    if (this.step() < REVIEW) this.next();
    else this.send();
  }

  restart(): void {
    this.reference.set(null);
    this.show(0);
  }

  protected showError(control: AbstractControl | null): boolean {
    return !!control && control.touched && control.invalid;
  }

  protected rangeError(f: Field): string {
    return this.p.t('err.number').replace('{min}', String(f.min)).replace('{max}', String(f.max));
  }

  protected optionLabel(option: string | number): string {
    return typeof option === 'number' ? String(option) : this.p.t('o.' + option);
  }

  protected display(section: SectionKey, f: Field): string {
    const value = this.store.form.controls[section].controls[f.key].value;
    if (f.kind === 'toggle') return this.p.t(value ? 'yes' : 'no');
    return f.kind === 'choice' ? this.optionLabel(value) : this.p.format(value);
  }

  private show(index: number): void {
    this.failure.set('');
    this.failureDetail.set('');
    this.step.set(index);
    afterNextRender(() => this.heading()?.nativeElement.focus(), { injector: this.injector });
  }

  private send(): void {
    if (this.submitting()) return;
    const form = this.store.form;
    if (form.invalid) {
      form.markAllAsTouched();
      const bad = SECTION_KEYS.findIndex((k) => form.controls[k].invalid);
      if (bad >= 0) this.show(bad);
      return;
    }
    this.submitting.set(true);
    this.failure.set('');
    this.failureDetail.set('');
    this.api
      .submit({
        ...this.store.scope(),
        ...this.store.contact(),
        services: [],
        lang: this.p.lang(),
        website: this.website.value,
      })
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (res) => {
          this.reference.set(res.quoteReference ?? '');
          this.store.reset();
        },
        error: (err: HttpErrorResponse) => this.onError(err),
      });
  }

  private failureKey(status: number): string {
    if (status === 0) return 'err.network';
    if (status === 403) return 'err.origin';
    if (status === 429) return 'err.rate';
    return status === 400 ? 'err.bad' : 'err.server';
  }

  private onError(err: HttpErrorResponse): void {
    const body = err.error as ApiError | null;
    const fields = err.status === 400 ? Object.keys(body?.errors ?? {}) : [];
    if (!fields.length) {
      this.failure.set(this.failureKey(err.status));
      const status = err.status ? `HTTP ${err.status}` : 'HTTP 0';
      this.failureDetail.set(body?.errorId ? `${status}, ${this.p.t('err.incident')} ${body.errorId}` : status);
      return;
    }
    let target = REVIEW;
    for (const name of fields) {
      // Scope errors arrive as "network.branchCount", contact errors as "email".
      const path = name.includes('.') ? name : `contact.${name}`;
      const control = this.store.form.get(path);
      control?.setErrors({ server: true });
      control?.markAsTouched();
      const index = SECTION_KEYS.indexOf(path.split('.')[0] as SectionKey);
      if (control && index >= 0) target = Math.min(target, index);
    }
    if (target !== REVIEW) this.show(target);
    this.failure.set('err.invalid');
  }
}
