/** Mirrors com.lifelab.user.dto.UserResponse on the backend. */
export type CurrentUser = {
  id: string;
  email: string;
  displayName: string;
  emailVerified: boolean;
  roles: string[];
};
