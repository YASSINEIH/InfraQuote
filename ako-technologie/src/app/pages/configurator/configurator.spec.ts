import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Configurator } from './configurator';
import { ScopeStore } from '../../core/scope.store';

const estimate = {
  success: true, currency: 'MAD', estimatedDailyLogGb: 4, estimatedManDays: 10,
  estimatedSetupCost: 35000, estimatedMonthlySocCost: 1000,
};

describe('Configurator', () => {
  let http: HttpTestingController;
  let store: ScopeStore;
  let component: Configurator;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    store = TestBed.inject(ScopeStore);
    component = TestBed.createComponent(Configurator).componentInstance;
  });

  afterEach(() => vi.useRealTimers());

  const fillContact = () =>
    store.form.controls.contact.patchValue({
      prenom: 'Sara', nom: 'Idrissi', email: 'sara@example.com', localisation: 'Agadir',
      description: 'Refonte réseau et supervision.',
    });

  const goToReview = () => {
    component.next();
    component.next();
    component.next();
  };

  it('debounces the preview and keeps the last estimate while recalculating', () => {
    vi.advanceTimersByTime(300);
    http.expectOne('/api/devis/preview').flush(estimate);
    expect(store.preview().status).toBe('ready');

    store.form.controls.network.controls['branchCount'].setValue(2);
    store.form.controls.network.controls['branchCount'].setValue(3);
    vi.advanceTimersByTime(300);

    expect(store.preview().status).toBe('loading');
    expect(store.preview().estimate).toEqual(estimate);
    const request = http.expectOne('/api/devis/preview');
    expect(request.request.body.network.branchCount).toBe(3);
  });

  it('does not call the API or advance while a section is invalid', () => {
    store.form.controls.network.controls['branchCount'].setValue(0);
    vi.advanceTimersByTime(300);
    http.expectNone('/api/devis/preview');
    expect(store.preview().status).toBe('invalid');

    component.next();
    expect(component.step()).toBe(0);
  });

  it('submits the whole scope and shows the reference', () => {
    goToReview();
    fillContact();
    component.onSubmit();

    const request = http.expectOne('/api/devis');
    expect(request.request.body).toMatchObject({
      services: [], lang: 'fr', website: '', niveauUrgence: 'normale',
      network: { branchCount: 1 }, security: { logRetentionDays: 90 },
    });
    request.flush({ success: true, message: '', id: 1, quoteReference: 'AKO-2026-000001' });

    expect(component.reference()).toBe('AKO-2026-000001');
    expect(component.submitting()).toBe(false);
  });

  it('releases the button after a server error', () => {
    goToReview();
    fillContact();
    component.onSubmit();
    http.expectOne('/api/devis').flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.submitting()).toBe(false);
    expect(component.failure()).toBe('err.server');
  });

  it('returns to the step that holds a rejected field', () => {
    goToReview();
    fillContact();
    component.onSubmit();
    http.expectOne('/api/devis').flush(
      { success: false, errors: { 'systems.backupTier': 'x' } },
      { status: 400, statusText: 'Bad Request' },
    );

    expect(component.step()).toBe(1);
    expect(component.failure()).toBe('err.invalid');
  });

  it.each([
    [403, 'err.origin'],
    [0, 'err.network'],
    [400, 'err.bad'],
    [429, 'err.rate'],
  ])('explains an HTTP %i failure with %s', (status, key) => {
    goToReview();
    fillContact();
    component.onSubmit();
    const request = http.expectOne('/api/devis');
    if (status === 0) request.error(new ProgressEvent('error'));
    else request.flush({}, { status, statusText: 'x' });

    expect(component.failure()).toBe(key);
    expect(component.failureDetail()).toBe(`HTTP ${status}`);
  });

  it('shows the incident reference of a server error', () => {
    goToReview();
    fillContact();
    component.onSubmit();
    http.expectOne('/api/devis').flush(
      { success: false, errorId: 'ab12cd34' },
      { status: 500, statusText: 'Server Error' },
    );

    expect(component.failureDetail()).toContain('ab12cd34');
  });
});
