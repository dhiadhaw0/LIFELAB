/** Mirrors com.lifelab.user.dto.UserResponse on the backend. Null fields are omitted by the server. */
export type CurrentUser = {
  id: string;
  email: string;
  displayName: string;
  bio?: string;
  /** Same-origin URL of the public avatar image, when one is set. */
  avatarUrl?: string;
  emailVerified: boolean;
  /** Whether other people can find this profile. Off until the user turns it on. */
  publicProfile: boolean;
  roles: string[];
  /** ISO-8601 instant. */
  createdAt: string;
};
