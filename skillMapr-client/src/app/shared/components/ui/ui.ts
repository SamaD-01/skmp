import { Component, computed, input } from '@angular/core';

const BADGE: Record<string, string> = {
  PENDING: 'bg-amber-500/15 text-amber-300',
  APPROVED: 'bg-green-500/15 text-green-300',
  REJECTED: 'bg-red-500/15 text-red-300',
  WITHDRAWN: 'bg-gray-500/20 text-gray-300',
  OPEN: 'bg-blue-500/15 text-blue-300',
  IN_PROGRESS: 'bg-purple-500/15 text-purple-300',
  CLOSED: 'bg-gray-500/20 text-gray-300',
  ACTIVE: 'bg-green-500/15 text-green-300',
  INACTIVE: 'bg-red-500/15 text-red-300',
  ASSIGNED: 'bg-green-500/15 text-green-300',
  OVERDUE: 'bg-red-500/15 text-red-300',
  COMPLETED: 'bg-green-500/15 text-green-300',
};

const LABEL: Record<string, string> = {
  PENDING: 'Pending review',
  IN_PROGRESS: 'In progress',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  WITHDRAWN: 'Withdrawn',
  OPEN: 'Open',
  CLOSED: 'Closed',
  ACTIVE: 'Active',
  INACTIVE: 'Inactive',
  ASSIGNED: 'Assigned',
  OVERDUE: 'Overdue',
  COMPLETED: 'Completed',
};

/** Coloured status pill. Unknown statuses render neutrally. */
@Component({
  selector: 'app-status',
  template: `<span class="badge" [class]="cls()">{{ text() }}</span>`,
})
export class StatusBadge {
  status = input.required<string>();
  label = input<string | null>(null);
  protected cls = computed(() => BADGE[this.status()] ?? 'bg-gray-500/20 text-gray-300');
  protected text = computed(() => this.label() ?? LABEL[this.status()] ?? this.status());
}

/** One figure on a dashboard. */
@Component({
  selector: 'app-stat',
  template: `
    <div class="card">
      <p class="text-sm text-gray-400">{{ label() }}</p>
      <p class="mt-2 text-3xl font-bold text-white">{{ value() }}</p>
      @if (hint()) { <p class="mt-1 text-xs text-gray-500">{{ hint() }}</p> }
    </div>`,
})
export class StatCard {
  label = input.required<string>();
  value = input.required<number | string>();
  hint = input<string | null>(null);
}

/** Horizontal progress bar with an accessible value. */
@Component({
  selector: 'app-progress',
  host: { class: 'block w-full min-w-0 flex-1' },
  template: `
    <div class="h-2 w-full overflow-hidden rounded-full bg-gray-800" role="progressbar"
         [attr.aria-valuenow]="value()" aria-valuemin="0" aria-valuemax="100">
      <div class="h-full rounded-full bg-gradient-to-r from-purple-500 to-blue-500 transition-all" [style.width.%]="value()"></div>
    </div>`,
})
export class ProgressBar {
  value = input.required<number>();
}

/** Loading / error / empty wrapper for lists. */
@Component({
  selector: 'app-state',
  // Projected children keep the vertical rhythm of the page they sit in.
  host: { class: 'block space-y-6' },
  template: `
    @if (loading()) {
      <div class="flex items-center gap-3 p-6 text-sm text-gray-400" role="status">
        <span class="h-4 w-4 animate-spin rounded-full border-2 border-gray-600 border-t-purple-500"></span> Loading…
      </div>
    } @else if (error()) {
      <div class="alert-error">{{ error() }}</div>
    } @else if (empty()) {
      <div class="empty">{{ emptyText() }}</div>
    } @else {
      <ng-content />
    }`,
})
export class ViewState {
  loading = input(false);
  error = input<string | null>(null);
  empty = input(false);
  emptyText = input('Nothing here yet.');
}
