// src/main.ts or app.config.ts
import { bootstrapApplication } from '@angular/platform-browser';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { importProvidersFrom, provideBrowserGlobalErrorListeners, provideZoneChangeDetection } from '@angular/core';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';

import { App } from './app';
import { routes } from './app.routes';
import { authInterceptor } from './core/interceptors/auth.interceptor';

// Bootstrap the application with proper configuration
bootstrapApplication(App, {
  providers: [
    // Enable Fetch API for HttpClient
    provideHttpClient(
      withFetch(),  // This enables Fetch API support
      withInterceptors([authInterceptor])
    ),
    provideRouter(routes),
    importProvidersFrom(BrowserAnimationsModule)
  ]
}).catch(err => console.error(err));

// Alternative if using app.config.ts:
export const appConfig = {
  providers: [
    provideHttpClient(
      withFetch(),  // Enable Fetch API
      withInterceptors([authInterceptor])
    ),
    provideRouter(routes),
    importProvidersFrom(BrowserAnimationsModule),
    provideBrowserGlobalErrorListeners(),
    provideZoneChangeDetection({ eventCoalescing: true }),
  ]
};
