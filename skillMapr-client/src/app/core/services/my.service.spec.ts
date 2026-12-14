import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MyService } from './my.service';
import { SkillsService } from './skills.service';
import { API_URL } from '../api.config';

describe('Collaborator and skill services', () => {
  let http: HttpTestingController;
  let my: MyService;
  let skills: SkillsService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    my = TestBed.inject(MyService);
    skills = TestBed.inject(SkillsService);
  });

  afterEach(() => http.verify());

  it('sends a join request with its message', () => {
    my.requestToJoin(7, 'hello').subscribe();
    const req = http.expectOne(`${API_URL}/me/projects/7/requests`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ message: 'hello' });
    req.flush({});
  });

  it('withdraws a pending request', () => {
    my.withdraw(3).subscribe();
    const req = http.expectOne(`${API_URL}/me/project-requests/3/withdraw`);
    expect(req.request.method).toBe('POST');
    req.flush({});
  });

  it('ticks and unticks a learning step', () => {
    my.setStep(4, 9, true).subscribe();
    const req = http.expectOne(`${API_URL}/me/learning/4/steps/9`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ done: true });
    req.flush({});
  });

  it('loads the global skill catalogue', () => {
    skills.catalogue().subscribe(list => expect(list.length).toBe(1));
    const req = http.expectOne(`${API_URL}/skills`);
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 1, name: 'Java' }]);
  });
});
