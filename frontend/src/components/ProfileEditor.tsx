import { useEffect, useState, type FormEvent } from 'react';
import {
  AVATAR_TYPES,
  MAX_AVATAR_BYTES,
  MAX_PROFILE_DESCRIPTION_LENGTH,
  removeAvatar,
  updateProfile,
  uploadAvatar,
  type ProfileDto,
} from '../profileApi';
import { VideoApiError } from '../videosApi';
import ProfileAvatar from './ProfileAvatar';

interface Props {
  profile: ProfileDto;
  onSaved: (profile: ProfileDto) => void;
  onCancel: () => void;
}

const validateAvatar = (file: File | null): string | undefined => {
  if (!file) return undefined;
  if (!AVATAR_TYPES.includes(file.type)) return 'Choose a PNG, JPEG or WebP image';
  if (file.size === 0) return 'The image is empty';
  if (file.size > MAX_AVATAR_BYTES) return 'The image must be 2 MB or smaller';
  return undefined;
};

// jsdom (tests) has no object URLs: the preview is just skipped there.
const previewOf = (file: File | null): string | null =>
  file && typeof URL.createObjectURL === 'function' ? URL.createObjectURL(file) : null;

/** US-03: the signed-in user edits their description and avatar. Only what changed is sent. */
const ProfileEditor = ({ profile, onSaved, onCancel }: Props) => {
  const [description, setDescription] = useState(profile.description ?? '');
  const [avatar, setAvatar] = useState<File | null>(null);
  const [removeCurrent, setRemoveCurrent] = useState(false);
  const [preview, setPreview] = useState<string | null>(null);
  const [avatarError, setAvatarError] = useState<string | undefined>();
  const [descriptionError, setDescriptionError] = useState<string | undefined>();
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    const url = previewOf(avatar);
    setPreview(url);
    return () => {
      if (url) URL.revokeObjectURL(url);
    };
  }, [avatar]);

  const chooseAvatar = (file: File | null) => {
    setAvatar(file);
    setRemoveCurrent(false);
    setAvatarError(validateAvatar(file));
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const tooLong = description.trim().length > MAX_PROFILE_DESCRIPTION_LENGTH;
    const fileError = validateAvatar(avatar);
    setDescriptionError(
      tooLong ? `The description must be ${MAX_PROFILE_DESCRIPTION_LENGTH} characters or fewer` : undefined
    );
    setAvatarError(fileError);
    setFormError('');
    if (tooLong || fileError) return;

    setSaving(true);
    try {
      let saved = profile;
      if (avatar) saved = await uploadAvatar(avatar);
      else if (removeCurrent) saved = await removeAvatar();
      if (description.trim() !== (profile.description ?? '')) saved = await updateProfile(description);
      onSaved(saved);
    } catch (error) {
      setFormError(error instanceof VideoApiError ? error.message : 'Could not save your profile. Try again.');
      setSaving(false);
    }
  };

  const hasAvatar = profile.avatarVersion !== null && !removeCurrent;

  return (
    <form className="pt-profile-editor" aria-label="Edit profile" onSubmit={handleSubmit} noValidate>
      {formError && (
        <div className="alert alert-danger" role="alert">
          {formError}
        </div>
      )}
      <div className="pt-profile-editor-avatar">
        <ProfileAvatar profile={removeCurrent ? null : profile} src={preview} />
        <div className="flex-grow-1">
          <label htmlFor="profile-avatar" className="form-label">
            Avatar
          </label>
          <input
            id="profile-avatar"
            type="file"
            accept={AVATAR_TYPES.join(',')}
            className={`form-control${avatarError ? ' is-invalid' : ''}`}
            disabled={saving}
            onChange={(event) => chooseAvatar(event.target.files?.[0] ?? null)}
            aria-invalid={Boolean(avatarError)}
            aria-describedby={avatarError ? 'profile-avatar-error profile-avatar-hint' : 'profile-avatar-hint'}
          />
          <div id="profile-avatar-hint" className="form-text">
            PNG, JPEG or WebP, up to 2 MB.
          </div>
          {avatarError && (
            <div id="profile-avatar-error" className="invalid-feedback">
              {avatarError}
            </div>
          )}
          {hasAvatar && !avatar && (
            <button
              type="button"
              className="btn btn-link btn-sm px-0"
              disabled={saving}
              onClick={() => setRemoveCurrent(true)}
            >
              Remove avatar
            </button>
          )}
          {removeCurrent && <p className="form-text">Your avatar will be removed when you save.</p>}
        </div>
      </div>
      <div className="mb-3">
        <label htmlFor="profile-description" className="form-label">
          Description
        </label>
        <textarea
          id="profile-description"
          className={`form-control${descriptionError ? ' is-invalid' : ''}`}
          rows={4}
          value={description}
          maxLength={MAX_PROFILE_DESCRIPTION_LENGTH}
          placeholder="Tell other users about you and your videos"
          disabled={saving}
          onChange={(event) => {
            setDescription(event.target.value);
            setDescriptionError(undefined);
          }}
          aria-invalid={Boolean(descriptionError)}
          aria-describedby={descriptionError ? 'profile-description-error' : 'profile-description-count'}
        />
        <div id="profile-description-count" className="form-text">
          {description.trim().length}/{MAX_PROFILE_DESCRIPTION_LENGTH}
        </div>
        {descriptionError && (
          <div id="profile-description-error" className="invalid-feedback">
            {descriptionError}
          </div>
        )}
      </div>
      <div className="pt-video-form-actions">
        <button type="button" className="btn btn-outline-secondary" disabled={saving} onClick={onCancel}>
          Cancel
        </button>
        <button type="submit" className="btn btn-primary" disabled={saving}>
          {saving ? 'Saving...' : 'Save profile'}
        </button>
      </div>
    </form>
  );
};

export default ProfileEditor;
