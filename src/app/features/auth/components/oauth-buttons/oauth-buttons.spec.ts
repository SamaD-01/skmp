import { ComponentFixture, TestBed } from '@angular/core/testing';

import { OauthButtons } from './oauth-buttons';

describe('OauthButtons', () => {
  let component: OauthButtons;
  let fixture: ComponentFixture<OauthButtons>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [OauthButtons]
    })
    .compileComponents();

    fixture = TestBed.createComponent(OauthButtons);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
