import AuthService from "../auth/authService";

const Unauthorized = ({ keycloak }) => (
  <main className="message-page">
    <h1>You don't have access to this page</h1>
    <p className="muted">Ask your admin for access, or sign in with a different account.</p>
    <button type="button" className="btn btn-primary" onClick={() => AuthService.logout(keycloak)}>
      Sign in with another account
    </button>
  </main>
);

export default Unauthorized;
