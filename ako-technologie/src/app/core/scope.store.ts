import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, FormControl, FormGroup, ValidatorFn, Validators } from '@angular/forms';
import {
  Observable, Subject, catchError, debounceTime, distinctUntilChanged, map, merge, of, scan,
  startWith, switchMap,
} from 'rxjs';
import { Contact, Scope, SizingPreview } from './devis.models';
import { DevisService } from './devis.service';
import { Field, SECTIONS } from './fields';

export interface PreviewState {
  status: 'loading' | 'ready' | 'invalid' | 'error';
  /** Last successful estimate, kept on screen while recalculating. */
  estimate: SizingPreview | null;
}

const integer: ValidatorFn = (c: AbstractControl) =>
  c.value === null || Number.isInteger(c.value) ? null : { integer: true };

const minTrimmed = (length: number): ValidatorFn => (c: AbstractControl) =>
  String(c.value ?? '').trim().length >= length ? null : { minlength: true };

function sectionGroup(fields: readonly Field[]) {
  return new FormGroup<Record<string, FormControl>>(
    Object.fromEntries(
      fields.map((f) => [
        f.key,
        new FormControl(f.initial, {
          nonNullable: true,
          validators:
            f.kind === 'number'
              ? [Validators.required, Validators.min(f.min!), Validators.max(f.max!), integer]
              : [],
        }),
      ]),
    ),
  );
}

function text(max: number, min = 1, initial = '') {
  return new FormControl(initial, {
    nonNullable: true,
    validators: [...(min ? [minTrimmed(min)] : []), Validators.maxLength(max)],
  });
}

/** Holds the form so that answers survive navigating away from the configurator. */
@Injectable({ providedIn: 'root' })
export class ScopeStore {
  private readonly api = inject(DevisService);
  private readonly retry$ = new Subject<void>();

  readonly form = new FormGroup({
    network: sectionGroup(SECTIONS.network),
    systems: sectionGroup(SECTIONS.systems),
    security: sectionGroup(SECTIONS.security),
    contact: new FormGroup({
      prenom: text(80),
      nom: text(80),
      email: new FormControl('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.pattern(/^[^\s@]+@[^\s@]+\.[^\s@]+$/),
          Validators.maxLength(160),
        ],
      }),
      entreprise: text(120, 0),
      localisation: text(120),
      description: text(2000, 10),
      niveauUrgence: text(10, 1, 'normale'),
    }),
  });

  readonly preview = toSignal(this.previews(), {
    initialValue: { status: 'loading', estimate: null } as PreviewState,
  });

  scope(): Scope {
    const { network, systems, security } = this.form.getRawValue();
    return { network, systems, security } as unknown as Scope;
  }

  contact(): Contact {
    return this.form.controls.contact.getRawValue() as Contact;
  }

  retryPreview(): void {
    this.retry$.next();
  }

  reset(): void {
    this.form.reset();
  }

  private previews(): Observable<PreviewState> {
    const { network, systems, security } = this.form.controls;
    let attempt = 0;
    return merge(
      network.valueChanges,
      systems.valueChanges,
      security.valueChanges,
      this.retry$.pipe(map(() => ++attempt)),
    ).pipe(
      startWith(null),
      debounceTime(300),
      map(() => {
        const valid = network.valid && systems.valid && security.valid;
        return { scope: valid ? this.scope() : null, attempt };
      }),
      distinctUntilChanged((a, b) => JSON.stringify(a) === JSON.stringify(b)),
      // switchMap cancels the previous request, so a slow reply never overwrites a newer one.
      switchMap(({ scope }) =>
        scope === null
          ? of<PreviewState>({ status: 'invalid', estimate: null })
          : this.api.preview(scope).pipe(
              map((estimate): PreviewState => ({ status: 'ready', estimate })),
              startWith<PreviewState>({ status: 'loading', estimate: null }),
              catchError(() => of<PreviewState>({ status: 'error', estimate: null })),
            ),
      ),
      scan((previous, next) => ({ ...next, estimate: next.estimate ?? previous.estimate })),
    );
  }
}
