import React, { Component, ErrorInfo, ReactNode } from "react";

interface Props {
  children: ReactNode;
  fallback?: ReactNode;
}

interface State {
  hasError: boolean;
  error: Error | null;
  errorInfo: ErrorInfo | null;
}

export class KovianErrorBoundary extends Component<Props, State> {
  constructor(props: Props) {
    super(props);
    this.state = {
      hasError: false,
      error: null,
      errorInfo: null,
    };
  }

  static getDerivedStateFromError(error: Error): State {
    return {
      hasError: true,
      error,
      errorInfo: null,
    };
  }

  componentDidCatch(error: Error, errorInfo: ErrorInfo): void {
    this.setState({ errorInfo });
    // Production telemetry / monitoring integration point
    console.error("[KOVIAN ErrorBoundary] Uncaught render exception:", error, errorInfo);
  }

  handleReset = (): void => {
    this.setState({
      hasError: false,
      error: null,
      errorInfo: null,
    });
  };

  handleReload = (): void => {
    window.location.reload();
  };

  handleGoHome = (): void => {
    window.location.href = "/";
  };

  render(): ReactNode {
    if (this.state.hasError) {
      if (this.props.fallback) {
        return this.props.fallback;
      }

      return (
        <div
          role="alert"
          aria-live="assertive"
          style={{
            minHeight: "100vh",
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            backgroundColor: "#f7f8fb",
            padding: "24px",
            fontFamily:
              'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
            color: "#202431",
          }}
        >
          <div
            style={{
              maxWidth: "520px",
              width: "100%",
              backgroundColor: "#ffffff",
              borderRadius: "16px",
              border: "1px solid #eceef3",
              boxShadow: "0 20px 48px -12px rgba(0, 143, 120, 0.12)",
              padding: "36px 32px",
              textAlign: "center",
            }}
          >
            {/* KOVIAN Brand Mark Icon */}
            <div
              style={{
                width: "56px",
                height: "56px",
                borderRadius: "16px",
                background: "linear-gradient(135deg, #00D9A9 0%, #008F78 100%)",
                color: "#ffffff",
                display: "grid",
                placeItems: "center",
                margin: "0 auto 20px",
                boxShadow: "0 8px 20px rgba(0, 143, 120, 0.25)",
                fontSize: "26px",
                fontWeight: 800,
              }}
            >
              K
            </div>

            <h1
              style={{
                fontSize: "22px",
                fontWeight: 800,
                color: "#202431",
                margin: "0 0 10px",
                letterSpacing: "-0.5px",
              }}
            >
              Algo não saiu como esperado
            </h1>

            <p
              style={{
                fontSize: "14px",
                lineHeight: "1.6",
                color: "#667085",
                margin: "0 0 24px",
              }}
            >
              Ocorreu um imprevisto durante a exibição desta tela. Suas informações
              estão protegidas e nenhum dado foi perdido.
            </p>

            <div
              style={{
                display: "flex",
                flexWrap: "wrap",
                gap: "12px",
                justifyContent: "center",
                marginBottom: "20px",
              }}
            >
              <button
                type="button"
                onClick={this.handleReset}
                style={{
                  backgroundColor: "#008F78",
                  color: "#ffffff",
                  border: "none",
                  borderRadius: "10px",
                  padding: "12px 22px",
                  fontSize: "13px",
                  fontWeight: 700,
                  cursor: "pointer",
                  boxShadow: "0 4px 12px rgba(0, 143, 120, 0.25)",
                  transition: "background-color 0.15s ease",
                }}
                onMouseOver={(e) =>
                  ((e.currentTarget as HTMLButtonElement).style.backgroundColor =
                    "#006B5B")
                }
                onMouseOut={(e) =>
                  ((e.currentTarget as HTMLButtonElement).style.backgroundColor =
                    "#008F78")
                }
              >
                Tentar novamente
              </button>

              <button
                type="button"
                onClick={this.handleGoHome}
                style={{
                  backgroundColor: "#ffffff",
                  color: "#343948",
                  border: "1px solid #dcdfe6",
                  borderRadius: "10px",
                  padding: "12px 20px",
                  fontSize: "13px",
                  fontWeight: 600,
                  cursor: "pointer",
                  transition: "border-color 0.15s ease",
                }}
                onMouseOver={(e) => {
                  (e.currentTarget as HTMLButtonElement).style.borderColor =
                    "#008F78";
                  (e.currentTarget as HTMLButtonElement).style.color = "#008F78";
                }}
                onMouseOut={(e) => {
                  (e.currentTarget as HTMLButtonElement).style.borderColor =
                    "#dcdfe6";
                  (e.currentTarget as HTMLButtonElement).style.color = "#343948";
                }}
              >
                Ir para o início
              </button>
            </div>

            {this.state.error && (
              <details
                style={{
                  textAlign: "left",
                  marginTop: "20px",
                  paddingTop: "16px",
                  borderTop: "1px solid #f0f1f5",
                  fontSize: "12px",
                  color: "#8892a4",
                }}
              >
                <summary
                  style={{
                    cursor: "pointer",
                    fontWeight: 600,
                    outline: "none",
                    marginBottom: "8px",
                  }}
                >
                  Detalhes técnicos do erro
                </summary>
                <pre
                  style={{
                    backgroundColor: "#f7f8fb",
                    padding: "12px",
                    borderRadius: "8px",
                    overflowX: "auto",
                    fontSize: "11px",
                    color: "#d96b6b",
                    margin: 0,
                    fontFamily: 'Consolas, Monaco, "Courier New", monospace',
                  }}
                >
                  {this.state.error.toString()}
                  {this.state.errorInfo?.componentStack}
                </pre>
              </details>
            )}
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}
