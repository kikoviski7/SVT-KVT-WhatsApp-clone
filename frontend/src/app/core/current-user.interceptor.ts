import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { SessionService } from './session.service';

export const currentUserInterceptor: HttpInterceptorFn = (req, next) => {
  const session = inject(SessionService);
  const userId = session.currentUserId();

  if (userId == null) {
    return next(req);
  }

  return next(
    req.clone({
      setHeaders: {
        'X-User-Id': String(userId)
      }
    })
  );
};
