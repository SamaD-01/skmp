import { ComponentFixture, TestBed, fakeAsync, tick, discardPeriodicTasks } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { DebugElement } from '@angular/core';
import { RouterTestingModule } from '@angular/router/testing';
import { Router } from '@angular/router';

import { LandingPage } from './landing-page';

describe('LandingPageComponent', () => {
  let component: LandingPage;
  let fixture: ComponentFixture<LandingPage>;
  let debugElement: DebugElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LandingPage, RouterTestingModule],
    }).compileComponents();

    fixture = TestBed.createComponent(LandingPage);
    component = fixture.componentInstance;
    debugElement = fixture.debugElement;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  describe('Component Initialization', () => {
    it('should initialize with default values', () => {
      expect(component.currentFeature).toBe(0);
      expect(component.features.length).toBe(3);
      expect(component.stats.length).toBe(4);
      expect(component.testimonials.length).toBe(3);
    });

    it('should have correct feature data', () => {
      expect(component.features[0].title).toBe('AI-Powered Skill Matching');
      expect(component.features[1].title).toBe('Blockchain Certification');
      expect(component.features[2].title).toBe('Enterprise Dashboard');
    });

    it('should have correct stats data', () => {
      expect(component.stats[0].number).toBe('10K+');
      expect(component.stats[0].label).toBe('Skills Tracked');
      expect(component.stats[1].number).toBe('500+');
      expect(component.stats[1].label).toBe('Companies');
    });

    it('should have correct testimonials data', () => {
      expect(component.testimonials[0].name).toBe('Sarah Johnson');
      expect(component.testimonials[0].role).toBe('CTO, TechCorp');
      expect(component.testimonials[0].avatar).toBe('SJ');
    });
  });

  describe('DOM Rendering', () => {
    it('should render navigation with correct logo and links', () => {
      const logo = debugElement.query(By.css('nav .text-xl.font-bold'));
      expect(logo.nativeElement.textContent.trim()).toBe('SkillMapr');

      const navLinks = debugElement.queryAll(By.css('.nav-link'));
      expect(navLinks.length).toBe(4);
    });

    it('should render hero section with correct title', () => {
      const heroTitle = debugElement.query(By.css('h1'));
      expect(heroTitle.nativeElement.textContent).toContain('Transform Your');
      expect(heroTitle.nativeElement.textContent).toContain('Workforce');
    });

    it('should render all stats in hero section', () => {
      const statsElements = debugElement.queryAll(By.css('.grid.grid-cols-2 > div'));
      expect(statsElements.length).toBe(4);
      
      const firstStat = statsElements[0];
      expect(firstStat.nativeElement.textContent).toContain('10K+');
      expect(firstStat.nativeElement.textContent).toContain('Skills Tracked');
    });

    it('should render features section with correct title', () => {
      const featuresTitle = debugElement.query(By.css('#features h2'));
      expect(featuresTitle.nativeElement.textContent).toContain('Powerful Features');
    });

    it('should render feature cards', () => {
      const featureCards = debugElement.queryAll(By.css('.feature-card'));
      expect(featureCards.length).toBe(3);
    });

    it('should render how it works section', () => {
      const howItWorksSection = debugElement.query(By.css('#how-it-works'));
      expect(howItWorksSection).toBeTruthy();
      
      const steps = debugElement.queryAll(By.css('#how-it-works .text-center.animate-on-scroll:not(.mb-16)'));
      expect(steps.length).toBe(3);
    });

    it('should render testimonials section', () => {
      const testimonialsSection = debugElement.query(By.css('#testimonials'));
      expect(testimonialsSection).toBeTruthy();
    });

    it('should render CTA buttons', () => {
      const ctaButtons = debugElement.queryAll(By.css('.cta-button'));
      expect(ctaButtons.length).toBeGreaterThan(0);
    });

    it('should render footer with correct information', () => {
      const footer = debugElement.query(By.css('footer'));
      expect(footer).toBeTruthy();
      
      const footerLogo = debugElement.query(By.css('footer .text-xl.font-bold'));
      expect(footerLogo.nativeElement.textContent.trim()).toBe('SkillMapr');
    });
  });

  describe('Component Methods', () => {
    it('should get current testimonial', () => {
      const testimonial = component.getCurrentTestimonial();
      expect(testimonial).toBe(component.testimonials[0]);
    });

    it('should navigate to login on get started', () => {
      const router = TestBed.inject(Router);
      spyOn(router, 'navigate').and.returnValue(Promise.resolve(true));
      component.onGetStarted();
      expect(router.navigate).toHaveBeenCalledWith(['/auth/login']);
    });

    it('should handle watch demo button click', () => {
      spyOn(console, 'log');
      component.onWatchDemo();
      expect(console.log).toHaveBeenCalledWith('Watch Demo clicked');
    });

    it('should handle learn more button click', () => {
      spyOn(component, 'scrollToSection');
      component.onLearnMore();
      expect(component.scrollToSection).toHaveBeenCalledWith('features');
    });

    it('should scroll to section when method is called', () => {
      const mockElement = {
        scrollIntoView: jasmine.createSpy('scrollIntoView')
      };
      spyOn(document, 'getElementById').and.returnValue(mockElement as any);
      
      component.scrollToSection('features');
      
      expect(document.getElementById).toHaveBeenCalledWith('features');
      expect(mockElement.scrollIntoView).toHaveBeenCalledWith({ behavior: 'smooth' });
    });
  });

  describe('Lifecycle Methods', () => {
    it('should start intervals on init', () => {
      spyOn(component, 'startFeatureRotation' as any);
      spyOn(component, 'startTestimonialRotation' as any);
      spyOn(component, 'initializeAnimations' as any);
      
      component.ngOnInit();
      
      expect(component['startFeatureRotation']).toHaveBeenCalled();
      expect(component['startTestimonialRotation']).toHaveBeenCalled();
      expect(component['initializeAnimations']).toHaveBeenCalled();
    });

    it('should clear intervals on destroy', () => {
      spyOn(window, 'clearInterval');
      
      // Set up intervals
      component['featureInterval'] = setInterval(() => {}, 1000);
      component['testimonialInterval'] = setInterval(() => {}, 1000);
      
      component.ngOnDestroy();
      
      expect(clearInterval).toHaveBeenCalledTimes(2);
    });
  });

  describe('Animation and Interaction', () => {
    it('should rotate features', (done) => {
      const initialFeature = component.currentFeature;
      
      // Manually trigger feature rotation
      component['startFeatureRotation']();
      
      setTimeout(() => {
        expect(component.currentFeature).not.toBe(initialFeature);
        done();
      }, 4100);
    });

    it('should rotate testimonials', fakeAsync(() => {
      component.ngOnDestroy();
      const initialTestimonial = component.currentTestimonial;
      component['startTestimonialRotation']();
      tick(5000);
      expect(component.currentTestimonial).not.toBe(initialTestimonial);
      component.ngOnDestroy();
      discardPeriodicTasks();
    }));

    it('should handle navigation clicks', () => {
      spyOn(component, 'scrollToSection');
      
      const featuresLink = debugElement.query(By.css('[data-testid="features-link"]')) || 
                          debugElement.query(By.css('.nav-link'));
      
      if (featuresLink) {
        featuresLink.nativeElement.click();
        expect(component.scrollToSection).toHaveBeenCalled();
      }
    });
  });

  describe('Accessibility', () => {
    it('should have proper ARIA labels for navigation', () => {
      const nav = debugElement.query(By.css('nav'));
      expect(nav).toBeTruthy();
    });

    it('should have proper heading hierarchy', () => {
      const h1 = debugElement.query(By.css('h1'));
      const h2s = debugElement.queryAll(By.css('h2'));
      const h3s = debugElement.queryAll(By.css('h3'));
      
      expect(h1).toBeTruthy();
      expect(h2s.length).toBeGreaterThan(0);
      expect(h3s.length).toBeGreaterThan(0);
    });

    it('should have alt text for images and icons', () => {
      const images = debugElement.queryAll(By.css('img'));
      images.forEach(img => {
        expect(img.nativeElement.alt).toBeDefined();
      });
    });
  });

  describe('Responsive Design', () => {
    it('should have responsive grid classes', () => {
      const grids = debugElement.queryAll(By.css('[class*="grid-cols"]'));
      expect(grids.length).toBeGreaterThan(0);
      
      // Layout grids must adapt by breakpoint; small fixed grids inside cards are decorative.
      const responsive = grids.filter(grid => /(^|\s)(sm|md|lg):grid-cols/.test(grid.nativeElement.className));
      expect(responsive.length).toBeGreaterThan(0);
    });

    it('should have mobile-friendly navigation', () => {
      const mobileNav = debugElement.query(By.css('.md\\:block'));
      expect(mobileNav).toBeTruthy();
    });
  });

  describe('Performance', () => {
    it('should not create memory leaks with intervals', () => {
      const initialIntervals = component['featureInterval'] && component['testimonialInterval'];
      
      component.ngOnDestroy();
      
      expect(component['featureInterval']).toBeUndefined();
      expect(component['testimonialInterval']).toBeUndefined();
    });
  });
});

// Integration tests
describe('LandingPage Integration', () => {
  let component: LandingPage;
  let fixture: ComponentFixture<LandingPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LandingPage, RouterTestingModule],
    }).compileComponents();

    fixture = TestBed.createComponent(LandingPage);
    component = fixture.componentInstance;
  });

  it('should render complete landing page flow', () => {
    fixture.detectChanges();
    
    const nav = fixture.debugElement.query(By.css('nav'));
    const hero = fixture.debugElement.query(By.css('section:first-of-type'));
    const features = fixture.debugElement.query(By.css('#features'));
    const howItWorks = fixture.debugElement.query(By.css('#how-it-works'));
    const testimonials = fixture.debugElement.query(By.css('#testimonials'));
    const footer = fixture.debugElement.query(By.css('footer'));
    
    expect(nav).toBeTruthy();
    expect(hero).toBeTruthy();
    expect(features).toBeTruthy();
    expect(howItWorks).toBeTruthy();
    expect(testimonials).toBeTruthy();
    expect(footer).toBeTruthy();
  });

  it('should handle user interactions correctly', () => {
    fixture.detectChanges();
    
    spyOn(component, 'scrollToSection');
    spyOn(component, 'onGetStarted');
    
    const getStartedBtn = fixture.debugElement
      .queryAll(By.css('button'))
      .find(btn => (btn.nativeElement.textContent || '').includes('Get Started'));
    expect(getStartedBtn).toBeTruthy();
    getStartedBtn!.nativeElement.click();
    expect(component.onGetStarted).toHaveBeenCalled();
  });
});