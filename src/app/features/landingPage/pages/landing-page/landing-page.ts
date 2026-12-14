import { CommonModule } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Router, RouterLink, RouterModule } from '@angular/router';

@Component({
  selector: 'app-landing-page',
  imports: [CommonModule, RouterModule, RouterLink],
  templateUrl: './landing-page.html',
  styleUrls: ['./landing-page.css']
})
export class LandingPage implements OnInit, OnDestroy {
  private router = inject(Router);
  currentFeature = 0;
  features = [
    {
      title: 'AI-Powered Skill Matching',
      description: 'Intelligent project assignments based on team capabilities',
      icon: 'M9.663 17h4.673M12 3v1m6.364 1.636l-.707.707M21 12h-1M4 12H3m3.343-5.657l-.707-.707m2.828 9.9a5 5 0 117.072 0l-.548.547A3.374 3.374 0 0014 18.469V19a2 2 0 11-4 0v-.531c0-.895-.356-1.754-.988-2.386l-.548-.547z'
    },
    {
      title: 'Blockchain Certification',
      description: 'Immutable skill verification with tamper-proof certificates',
      icon: 'M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z'
    },
    {
      title: 'Enterprise Dashboard',
      description: 'Comprehensive workforce management and analytics',
      icon: 'M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z'
    }
  ];

  stats = [
    { number: '10K+', label: 'Skills Tracked' },
    { number: '500+', label: 'Companies' },
    { number: '50K+', label: 'Professionals' },
    { number: '95%', label: 'Match Accuracy' }
  ];

  testimonials = [
    {
      name: 'Sarah Johnson',
      role: 'CTO, TechCorp',
      content: 'SkillMapr transformed how we assign projects. Our team efficiency improved by 40%.',
      avatar: 'SJ'
    },
    {
      name: 'Michael Chen',
      role: 'HR Director, InnovateLabs',
      content: 'The blockchain certification feature gives us confidence in our skill validations.',
      avatar: 'MC'
    },
    {
      name: 'Emily Rodriguez',
      role: 'Software Engineer',
      content: 'My career growth accelerated thanks to the intelligent project matching system.',
      avatar: 'ER'
    }
  ];

  private featureInterval: any;
  public currentTestimonial = 0;
  private testimonialInterval: any;

  ngOnInit() {
    this.startFeatureRotation();
    this.startTestimonialRotation();
    this.initializeAnimations();
  }

  ngOnDestroy() {
    if (this.featureInterval) {
      clearInterval(this.featureInterval);
      this.featureInterval = undefined;
    }
    if (this.testimonialInterval) {
      clearInterval(this.testimonialInterval);
      this.testimonialInterval = undefined;
    }
  }

  private startFeatureRotation() {
    this.featureInterval = setInterval(() => {
      this.currentFeature = (this.currentFeature + 1) % this.features.length;
    }, 4000);
  }

  private startTestimonialRotation() {
    this.testimonialInterval = setInterval(() => {
      this.currentTestimonial = (this.currentTestimonial + 1) % this.testimonials.length;
    }, 5000);
  }

  private initializeAnimations() {
    // Intersection Observer for scroll animations
    const observer = new IntersectionObserver((entries) => {
      entries.forEach(entry => {
        if (entry.isIntersecting) {
          entry.target.classList.add('animate-in');
        }
      });
    });

    // Observe all sections
    setTimeout(() => {
      document.querySelectorAll('.animate-on-scroll').forEach(el => {
        observer.observe(el);
      });
    }, 100);
  }

  getCurrentTestimonial() {
    return this.testimonials[this.currentTestimonial];
  }

  scrollToSection(sectionId: string) {
    const element = document.getElementById(sectionId);
    if (element) {
      element.scrollIntoView({ behavior: 'smooth' });
    }
  }

  onGetStarted() {
    // Accounts are created by administrators (no public sign-up), so start at login.
    this.router.navigate(['/auth/login']);
  }

  onWatchDemo() {
    // Open demo video or navigate to demo page
    console.log('Watch Demo clicked');
  }

  onLearnMore() {
    // Navigate to about page or scroll to features
    this.scrollToSection('features');
  }
}
