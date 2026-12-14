import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ProgressBar, StatusBadge, ViewState } from './ui';

@Component({
  imports: [StatusBadge, ProgressBar, ViewState],
  template: `
    <app-status status="PENDING" />
    <app-progress [value]="40" />
    <app-state [loading]="loading" [error]="error" [empty]="empty" emptyText="Nothing yet"><p id="content">content</p></app-state>`,
})
class Host {
  loading = false;
  error: string | null = null;
  empty = false;
}

describe('shared UI components', () => {
  function render(patch: Partial<Host> = {}) {
    const fixture = TestBed.createComponent(Host);
    Object.assign(fixture.componentInstance, patch);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('labels statuses for people, not with enum names', () => {
    expect(render().querySelector('app-status')?.textContent?.trim()).toBe('Pending review');
  });

  it('exposes progress to assistive technology', () => {
    const bar = render().querySelector('[role=progressbar]')!;
    expect(bar.getAttribute('aria-valuenow')).toBe('40');
  });

  it('shows content only when not loading, failed or empty', () => {
    expect(render().querySelector('#content')).not.toBeNull();
    expect(render({ loading: true }).querySelector('#content')).toBeNull();
    const failed = render({ error: 'Boom' });
    expect(failed.querySelector('#content')).toBeNull();
    expect(failed.textContent).toContain('Boom');
    expect(render({ empty: true }).textContent).toContain('Nothing yet');
  });
});
