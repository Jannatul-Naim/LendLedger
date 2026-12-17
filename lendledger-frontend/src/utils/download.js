// Helpers for file downloads (Excel reports).

/** File name from the "Content-Disposition: attachment; filename=..." header, or the fallback. */
function fileNameFrom(response, fallback) {
  const header = response.headers?.['content-disposition'] || '';
  const match = header.match(/filename="?([^";]+)"?/i);
  return match ? match[1] : fallback;
}

/** Let the browser save the bytes of an Axios blob response as a file. */
export function saveBlob(response, fallbackName) {
  const url = URL.createObjectURL(response.data);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileNameFrom(response, fallbackName);
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/**
 * With responseType 'blob' even an error answer (our JSON ErrorResponse) arrives as a Blob.
 * Turn it back into JSON so getErrorMessage() can show the real message.
 */
export async function readBlobError(error) {
  const data = error?.response?.data;
  if (data instanceof Blob) {
    try {
      error.response.data = JSON.parse(await data.text());
    } catch {
      // not JSON - keep the generic message
    }
  }
  return error;
}
