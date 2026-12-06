<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
  <xsl:output method="html" encoding="UTF-8"/>
  <xsl:variable name="base" select="/*/@contextPath"/>
  <xsl:variable name="query" select="concat('?format=', /*/@linkFormat)"/>

  <xsl:template match="/">
    <html lang="ru">
      <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8"/>
        <meta name="viewport" content="width=device-width, initial-scale=1"/>
        <title>Заявки и команды</title>
        <link rel="stylesheet" href="{$base}/style.css"/>
      </head>
      <body>
        <nav aria-label="Разделы">
          <a href="{$base}/api/tickets{$query}">Заявки</a>
          <a href="{$base}/api/teams{$query}">Команды</a>
          <a href="{$base}/">Формы</a>
        </nav>
        <main><xsl:apply-templates select="/*"/></main>
      </body>
    </html>
  </xsl:template>

  <xsl:template match="tickets">
    <h1>Заявки</h1>
    <xsl:if test="not(ticket)"><p>Заявок пока нет.</p></xsl:if>
    <xsl:if test="ticket">
      <div class="table-wrap">
        <table>
          <thead><tr><th>ID</th><th>Тема</th><th>Статус</th><th>Команда</th></tr></thead>
          <tbody>
            <xsl:for-each select="ticket">
              <tr>
                <td><xsl:value-of select="id"/></td>
                <td><a href="{$base}/api/tickets/{id}{$query}"><xsl:value-of select="title"/></a></td>
                <td><xsl:value-of select="status"/></td>
                <td><a href="{$base}/api/teams/{teamId}{$query}"><xsl:value-of select="teamId"/></a></td>
              </tr>
            </xsl:for-each>
          </tbody>
        </table>
      </div>
    </xsl:if>
  </xsl:template>

  <xsl:template match="teams">
    <h1>Команды</h1>
    <xsl:if test="not(team)"><p>Команд пока нет.</p></xsl:if>
    <xsl:if test="team">
      <div class="table-wrap">
        <table>
          <thead><tr><th>ID</th><th>Название</th><th>Почта</th></tr></thead>
          <tbody>
            <xsl:for-each select="team">
              <tr>
                <td><xsl:value-of select="id"/></td>
                <td><a href="{$base}/api/teams/{id}{$query}"><xsl:value-of select="name"/></a></td>
                <td><xsl:value-of select="email"/></td>
              </tr>
            </xsl:for-each>
          </tbody>
        </table>
      </div>
    </xsl:if>
  </xsl:template>

  <xsl:template match="ticket">
    <h1><xsl:value-of select="title"/></h1>
    <dl>
      <dt>Номер заявки</dt><dd><xsl:value-of select="id"/></dd>
      <dt>Описание</dt><dd><xsl:value-of select="description"/></dd>
      <dt>Статус</dt><dd><xsl:value-of select="status"/></dd>
      <dt>Команда</dt>
      <dd><a href="{$base}/api/teams/{teamId}{$query}"><xsl:value-of select="teamId"/></a></dd>
    </dl>
  </xsl:template>

  <xsl:template match="team">
    <h1><xsl:value-of select="name"/></h1>
    <dl>
      <dt>Номер команды</dt><dd><xsl:value-of select="id"/></dd>
      <dt>Почта</dt><dd><xsl:value-of select="email"/></dd>
    </dl>
    <p><a href="{$base}/api/tickets{$query}">Список заявок</a></p>
  </xsl:template>

  <xsl:template match="error">
    <h1>Ошибка <xsl:value-of select="status"/></h1>
    <p class="error"><xsl:value-of select="message"/></p>
  </xsl:template>
</xsl:stylesheet>
