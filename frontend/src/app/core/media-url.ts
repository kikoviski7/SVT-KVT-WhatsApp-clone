import { environment } from '../../environments/environment';

export function mediaUrl(path: string | null | undefined): string | null {
  if (!path) {
    return null;
  }
  if (path.startsWith('http://') || path.startsWith('https://')) {
    return path;
  }
  return `${environment.apiUrl}/media/${path.replace(/^\/+/, '')}`;
}
