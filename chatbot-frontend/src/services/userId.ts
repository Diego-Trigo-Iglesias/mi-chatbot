const STORAGE_KEY = 'chatbot-user-id';

/**
 * Identificador aleatorio de este navegador. No hay cuentas de usuario: conocerlo
 * basta para leer la conversación, por eso no se usa un nombre fácil de adivinar.
 */
export function getUserId(): string {
  let id = localStorage.getItem(STORAGE_KEY);
  if (!id) {
    // crypto.randomUUID() no existe en páginas http:// que no sean localhost.
    id = Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) => b.toString(16).padStart(2, '0')).join('');
    localStorage.setItem(STORAGE_KEY, id);
  }
  return id;
}
