import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { Oauth2SuccessComponent } from './oauth2-success';

describe('Oauth2SuccessComponent', () => {
  let component: Oauth2SuccessComponent;
  let fixture: ComponentFixture<Oauth2SuccessComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Oauth2SuccessComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]), provideNoopAnimations()]
    })
    .compileComponents();

    fixture = TestBed.createComponent(Oauth2SuccessComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
