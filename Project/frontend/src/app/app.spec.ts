import {TestBed} from '@angular/core/testing';
import {App} from './app';
import {
  HttpTestingController,
  provideHttpClientTesting
} from '@angular/common/http/testing';
import {provideHttpClient} from '@angular/common/http';

describe('App', () => {
  let httpTesting: HttpTestingController;
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    })
      .compileComponents();
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTesting.verify();
  });

  it('should create the app and display backend status UP', () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const req = httpTesting.expectOne('/api/health');
    expect(req.request.method).toBe('GET');

    req.flush({
      status: 'UP',
      timestamp: '2026-12-12T17:00:00Z',
    });
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('UP');
  });

  it('should display error message when /api/health fails', async () => {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();

    const req = httpTesting.expectOne('/api/health');
    req.flush('Service Unavailable', { status: 503, statusText: 'Service Unavailable' })
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).not.toContain('UP');
    expect(compiled.textContent).toContain('Nie udało się połączyć z backendem');
  });
});
