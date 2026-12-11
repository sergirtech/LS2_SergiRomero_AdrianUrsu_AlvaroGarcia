import { MAX_DESCRIPTION_LENGTH, MAX_TAGS, MAX_TITLE_LENGTH, parseTags, type VideoMetadataInput } from './videosApi';

/** Form state: tags stay as the text the user types ("rock, live") until submit. */
export interface MetadataForm {
  title: string;
  description: string;
  tags: string;
  category: string;
}

/** Error message per form field; a field without errors has no key. */
export type MetadataErrors = Partial<Record<keyof MetadataForm, string>>;

/** Initial state of the upload form. */
export const EMPTY_METADATA: MetadataForm = { title: '', description: '', tags: '', category: '' };

/**
 * Checks the form with the same rules as the backend (title required, length limits, at most {@link MAX_TAGS}
 * different tags), to show the errors before sending.
 * @param form current form values
 * @returns the errors; an empty object when the form is valid
 */
export const validateMetadata = (form: MetadataForm): MetadataErrors => {
  const errors: MetadataErrors = {};
  const title = form.title.trim();
  if (!title) {
    errors.title = 'Title is required';
  } else if (title.length > MAX_TITLE_LENGTH) {
    errors.title = `Title must have at most ${MAX_TITLE_LENGTH} characters`;
  }
  if (form.description.length > MAX_DESCRIPTION_LENGTH) {
    errors.description = `Description must have at most ${MAX_DESCRIPTION_LENGTH} characters`;
  }
  if (new Set(parseTags(form.tags).map((tag) => tag.toLowerCase())).size > MAX_TAGS) {
    errors.tags = `Use at most ${MAX_TAGS} tags`;
  }
  return errors;
};

/**
 * Turns the form into the data the API expects: trimmed texts and the tags text split into a list.
 * @param form a valid form (see {@link validateMetadata})
 */
export const toMetadataInput = (form: MetadataForm): VideoMetadataInput => ({
  title: form.title.trim(),
  description: form.description.trim(),
  tags: parseTags(form.tags),
  category: form.category,
});
