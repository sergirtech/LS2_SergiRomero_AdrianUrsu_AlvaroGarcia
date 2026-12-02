import defaultUser from '../assets/user/default-user.svg';
import { avatarUrl, type ProfileDto } from '../profileApi';

interface Props {
  profile: ProfileDto | null;
  className?: string;
  /** Shown instead of the saved avatar, e.g. the preview of a picture not uploaded yet. */
  src?: string | null;
}

/** The user's avatar, or the default picture when there is none (US-03). Decorative: the name is next to it. */
const ProfileAvatar = ({ profile, className = 'pt-profile-avatar', src }: Props) => (
  <img className={className} src={src ?? (profile ? avatarUrl(profile) : null) ?? defaultUser} alt="" />
);

export default ProfileAvatar;
