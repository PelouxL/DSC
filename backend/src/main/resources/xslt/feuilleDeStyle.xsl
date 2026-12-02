<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0"
    xmlns:xsl="http://www.w3.org/1999/XSL/Transform">

    <xsl:output method="html" encoding="UTF-8" indent="yes"/>

    <!-- FACTURE -->
    <xsl:template match="/facture">
        <html lang="fr">
            <head>
                <meta charset="UTF-8"/>
                <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
                <title>Facture - <xsl:value-of select="@id"/></title>

                <style>
                    * {
                        box-sizing: border-box;
                    }

                    body {
                        margin: 0;
                        padding: 40px 20px;
                        background: #e3f0e1;
                        color: #334155;
                        font-family: Arial, Helvetica, sans-serif;
                    }

                    .invoice {
                        max-width: 900px;
                        margin: auto;
                        padding: 45px;
                        background: white;
                        border-radius: 20px;
                        box-shadow: 0 8px 30px rgba(0,0,0,0.07);
                    }

                    .header {
                        display: flex;
                        justify-content: space-between;
                        align-items: flex-start;
                        gap: 20px;
                        padding-bottom: 30px;
                        border-bottom: 2px solid #d1e7d1;
                    }

                    .brand {
                        color: #047857;
                        font-size: 30px;
                        font-weight: bold;
                        margin: 0;
                    }

                    .subtitle {
                        color: #64748b;
                        margin-top: 8px;
                    }

                    .invoice-number {
                        text-align: right;
                        color: #64748b;
                        font-size: 14px;
                    }

                    .invoice-number strong {
                        display: block;
                        margin-top: 5px;
                        color: #047857;
                        font-size: 18px;
                    }

                    h2 {
                        margin-top: 35px;
                        margin-bottom: 18px;
                        color: #065f46;
                        font-size: 20px;
                    }

                    h3 {
                        margin-bottom: 10px;
                        color: #047857;
                        font-size: 16px;
                    }

                    .people {
                        display: grid;
                        grid-template-columns: 1fr 1fr;
                        gap: 20px;
                    }

                    .person-card, .info-card {
                        padding: 20px;
                        background: #f0f7ef;
                        border-radius: 14px;
                    }

                    .person-card p, .info-card p {
                        margin: 7px 0;
                        line-height: 1.5;
                    }

                    .label {
                        color: #64748b;
                        font-size: 13px;
                    }

                    .value {
                        font-weight: 600;
                        color: #334155;
                    }

                    .stay {
                        display: grid;
                        grid-template-columns: 1fr 1fr;
                        gap: 15px;
                    }

                    .stay-item {
                        padding: 18px;
                        border: 1px solid #dbe8dc;
                        border-radius: 12px;
                    }

                    .stay-item strong {
                        display: block;
                        margin-top: 8px;
                        color: #047857;
                        font-size: 18px;
                    }

                    .equipment {
                        display: flex;
                        flex-wrap: wrap;
                        gap: 10px;
                        padding: 0;
                        list-style: none;
                    }

                    .equipment li {
                        padding: 9px 14px;
                        background: #ecfdf5;
                        color: #047857;
                        border-radius: 20px;
                        font-size: 14px;
                    }

                    .price-table {
                        width: 100%;
                        border-collapse: collapse;
                        margin-top: 15px;
                    }

                    .price-table td {
                        padding: 14px 10px;
                        border-bottom: 1px solid #e2e8f0;
                    }

                    .price-table td:last-child {
                        text-align: right;
                        font-weight: 600;
                    }

                    .total {
                        margin-top: 20px;
                        padding: 25px;
                        background: #047857;
                        color: white;
                        border-radius: 14px;
                        display: flex;
                        justify-content: space-between;
                        align-items: center;
                        gap: 15px;
                    }

                    .total strong {
                        font-size: 26px;
                    }

                    .footer {
                        margin-top: 35px;
                        padding-top: 20px;
                        border-top: 1px solid #e2e8f0;
                        text-align: center;
                        color: #94a3b8;
                        font-size: 13px;
                    }

                    @media (max-width: 600px) {
                        body {
                            padding: 15px;
                        }

                        .invoice {
                            padding: 22px;
                        }

                        .header {
                            flex-direction: column;
                        }

                        .invoice-number {
                            text-align: left;
                        }

                        .people, .stay {
                            grid-template-columns: 1fr;
                        }

                        .total {
                            flex-direction: column;
                            align-items: flex-start;
                        }
                    }

                    .actions {
                        text-align: center;
                        margin: 20px 0;
                    }

                    .actions a {
                        display: inline-block;
                        margin: 0 8px;
                        padding: 12px 20px;
                        background-color: #3B8C70;
                        color: white;
                        text-decoration: none;
                        border-radius: 8px;
                        font-weight: bold;
                    }

                    .actions a:hover {
                        background-color: #2D6E57;
                    }
                    
                    html, body {
                        margin: 0 !important;
                        padding: 0 !important;
                        width: 100%;
                    }

                    @media print {
                            .no-print {
                                display: none;
                            }
                    }

                </style>
                <script src="https://cdn.tailwindcss.com"></script>
            </head>

            <body class="m-0 min-h-screen bg-[#E3F0E1] font-sans text-slate-800">
                <nav aria-label="Navigation principale"
                    style="position: sticky; top: 0; left: 0; width: 100%; margin: 0; box-sizing: border-box;"
                    class="z-10 border-b border-emerald-100 bg-white/80 backdrop-blur">
                    <div class="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-4 py-3">
                        <a href="/" class="flex shrink-0 items-center gap-2 text-emerald-700">
                            <span class="flex h-9 w-9 items-center justify-center rounded-full bg-emerald-600 text-white">❄</span>
                            <span class="flex flex-col leading-tight">
                                <span class="text-xl font-bold">AlloFraicheur</span>
                                <span class="text-xs font-medium text-slate-500">Boulogne-sur-Mer</span>
                            </span>
                        </a>
                        <ul class="flex flex-wrap items-center gap-1 text-sm font-medium text-slate-700">
                            <li>
                                <a href="/" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">Accueil</a>
                            </li>
                            <li>
                                <a href="/info" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">À propos</a>
                            </li>
                            <li>
                                <a href="/activites" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">Activités</a>
                            </li>
                            <li>
                                <a href="/logement" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">Logements</a>
                            </li>
                            <li>
                                <a href="/creeLogement" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">Ajouter un logement</a>
                            </li>
                            <li>
                                <a href="/profil" class="rounded-full px-4 py-2 transition hover:bg-emerald-50 hover:text-emerald-700">Profil</a>
                            </li>
                        </ul>
                    </div>
                </nav>
                <div class="mx-auto max-w-4xl px-4 pt-6">
                    <a href="{concat('/reservation/', substring-after(location/logement/@id, 'logement-'))}"
                    class="inline-flex items-center gap-2 text-sm font-semibold text-emerald-700 transition hover:text-emerald-900">
                        <span>←</span>
                        Retour à la réservation
                    </a>
                </div>
                <br/>
                <main class="invoice">

                    <!-- EN-TETE -->
                    <header class="header">
                        <div>
                            <h1 class="brand">❄ AlloFraicheur</h1>
                            <p class="subtitle">Votre facture de réservation</p>
                        </div>

                        <div class="invoice-number">
                            Facture n°
                            <strong><xsl:value-of select="@id"/></strong>
                            <p>
                                Émise le
                                <xsl:call-template name="afficherDate">
                                    <xsl:with-param name="date" select="dateEmission"/>
                                </xsl:call-template>
                            </p>
                        </div>
                    </header>

                    <!-- TELECHARGER XML ET PDF -->
                    <div class="actions no-print">
                        <a>
                            <xsl:attribute name="href">
                                <xsl:text>/reservation/</xsl:text>
                                <xsl:value-of select="substring-after(@id, 'facture-')"/>
                                <xsl:text>/facture/xml</xsl:text>
                            </xsl:attribute>
                            Télécharger le XML
                        </a>

                        <a>
                            <xsl:attribute name="href">
                                <xsl:text>/reservation/</xsl:text>
                                <xsl:value-of select="substring-after(@id, 'facture-')"/>
                                <xsl:text>/facture/pdf</xsl:text>
                            </xsl:attribute>
                            Télécharger le PDF
                        </a>
                    </div>

                    <!-- PERSONNES -->
                    <section>
                        <h2>Informations des parties</h2>

                        <div class="people">
                            <xsl:apply-templates select="personnes/proprietaire"/>
                            <xsl:apply-templates select="personnes/locataire"/>
                        </div>
                    </section>

                    <!-- SEJOUR -->
                    <section>
                        <h2>Détails du séjour</h2>

                        <div class="stay">
                            <div class="stay-item">
                                <span class="label">Arrivée</span>
                                <strong>
                                    <xsl:apply-templates select="location/dates/dateDebut"/>
                                </strong>
                            </div>

                            <div class="stay-item">
                                <span class="label">Départ</span>
                                <strong>
                                    <xsl:apply-templates select="location/dates/dateFin"/>
                                </strong>
                            </div>

                            <div class="stay-item">
                                <span class="label">Nombre de nuits</span>
                                <strong>
                                    <xsl:value-of select="location/nombreNuits"/>
                                </strong>
                            </div>

                            <div class="stay-item">
                                <span class="label">Voyageurs</span>
                                <strong>
                                    <xsl:value-of select="location/nombreVoyageurs"/>
                                </strong>
                            </div>
                        </div>
                    </section>

                    <!-- LOGEMENT -->
                    <section>
                        <h2>Logement</h2>

                        <div class="info-card">
                            <xsl:apply-templates select="location/logement/adresse"/>

                            <p>
                                <span class="value">Lits simples :</span>
                                <xsl:text> </xsl:text>
                                <xsl:value-of select="location/logement/chambres/litsSimples"/>
                            </p>

                            <p>
                                <span class="value">Lits doubles :</span>
                                <xsl:text> </xsl:text>
                                <xsl:value-of select="location/logement/chambres/litsDoubles"/>
                            </p>

                            <h3>Équipements</h3>

                            <ul class="equipment">
                                <xsl:apply-templates select="location/logement/garage"/>
                                <xsl:apply-templates select="location/logement/piscine"/>
                                <xsl:apply-templates select="location/logement/climatisation"/>
                                <xsl:apply-templates select="location/logement/chauffage"/>
                            </ul>
                        </div>
                    </section>

                    <!-- TARIFICATION -->
                    <section>
                        <h2>Détail du tarif</h2>

                        <table class="price-table">
                            <tr>
                                <td>Prix par nuit</td>
                                <td>
                                    <xsl:value-of select="location/montantParNuit"/>
                                    <xsl:text> </xsl:text>
                                    <xsl:value-of select="location/montantParNuit/@devise"/>
                                </td>
                            </tr>

                            <tr>
                                <td>Nombre de nuits</td>
                                <td>
                                    <xsl:value-of select="location/nombreNuits"/>
                                </td>
                            </tr>
                        </table>

                        <div class="total">
                            <span>Montant total du séjour</span>
                            <strong>
                                <xsl:value-of select="location/montantTotal"/>
                                <xsl:text> </xsl:text>
                                <xsl:value-of select="location/montantTotal/@devise"/>
                            </strong>
                        </div>
                    </section>

                    <!-- PIED DE PAGE -->
                    <footer class="footer">
                        Merci d'avoir choisi AlloFraicheur !
                    </footer>

                </main>
            </body>
        </html>
    </xsl:template>

    <!-- PERSONNES -->
    <xsl:template match="proprietaire | locataire">
        <div class="person-card">
            <h3>
                <xsl:choose>
                    <xsl:when test="self::proprietaire">Propriétaire</xsl:when>
                    <xsl:otherwise>Locataire</xsl:otherwise>
                </xsl:choose>
            </h3>

            <p class="value">
                <xsl:for-each select="prenom">
                    <xsl:value-of select="."/>
                    <xsl:text> </xsl:text>
                </xsl:for-each>
                <xsl:value-of select="nom"/>
            </p>

            <p>
                <span class="label">Téléphone :</span>
                <xsl:text> </xsl:text>
                <xsl:value-of select="telephone"/>
            </p>

            <xsl:apply-templates select="adresse"/>
        </div>
    </xsl:template>

    <!-- ADRESSE -->
    <xsl:template match="adresse">
        <p>
            <span class="value">Adresse :</span>
            <br/>
            <xsl:value-of select="numero"/>
            <xsl:text> </xsl:text>
            <xsl:value-of select="voie"/>
            <br/>
            <xsl:value-of select="codePostal"/>
            <xsl:text> </xsl:text>
            <xsl:value-of select="ville"/>
        </p>
    </xsl:template>

    <!-- DATES -->
    <xsl:template match="dateDebut | dateFin">
        <xsl:call-template name="afficherDate">
            <xsl:with-param name="date" select="."/>
        </xsl:call-template>
    </xsl:template>

    <xsl:template name="afficherDate">
        <xsl:param name="date"/>

        <xsl:value-of select="$date/jour"/>
        <xsl:text>/</xsl:text>
        <xsl:value-of select="$date/mois"/>
        <xsl:text>/</xsl:text>
        <xsl:value-of select="$date/annee"/>
    </xsl:template>

    <!-- EQUIPEMENTS -->
    <xsl:template match="garage">
        <li>Garage</li>
    </xsl:template>

    <xsl:template match="piscine">
        <li>
            Piscine
            <xsl:if test="@couverte = 'oui'">
                <xsl:text> couverte</xsl:text>
            </xsl:if>
            <xsl:text> - </xsl:text>
            <xsl:value-of select="@type"/>
            <xsl:text> - </xsl:text>
            <xsl:text>Nettoyage : </xsl:text>
            <xsl:value-of select="@nettoyage"/>
        </li>
    </xsl:template>

    <xsl:template match="climatisation">
        <li>
            Climatisation :
            <xsl:value-of select="@type"/>
        </li>
    </xsl:template>

    <xsl:template match="chauffage">
        <li>
            Chauffage :
            <xsl:value-of select="@type"/>
        </li>
    </xsl:template>

</xsl:stylesheet>