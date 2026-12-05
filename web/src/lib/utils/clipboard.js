export async function copyText(text) {
	if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
		try {
			await navigator.clipboard.writeText(text);
			return true;
		} catch (error) {
			/* Fall through to the selection-based fallback. */
		}
	}

	if (typeof document === 'undefined') return false;

	const field = document.createElement('textarea');
	field.value = text;
	field.setAttribute('readonly', '');
	field.style.position = 'fixed';
	field.style.opacity = '0';
	field.style.pointerEvents = 'none';
	document.body.appendChild(field);
	field.select();
	field.setSelectionRange(0, text.length);

	let copied = false;
	try {
		copied = document.execCommand('copy');
	} catch (error) {
		copied = false;
	}
	field.remove();
	return copied;
}
