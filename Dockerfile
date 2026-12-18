FROM quay.io/wildfly/wildfly:41.0.1.Final-jdk21

# same two changes as wildfly-setup.cli
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --commands="embed-server -c=standalone-full.xml,\
/subsystem=undertow/application-security-domain=other:write-attribute(name=integrated-jaspi,value=false),\
/subsystem=ee:write-attribute(name=spec-descriptor-property-replacement,value=true),\
stop-embedded-server" \
 && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history/current

# build the war first: mvnw package
COPY target/Lab2JEE-1.0-SNAPSHOT.war /opt/jboss/wildfly/standalone/deployments/

# standalone-full.xml = the profile with JMS (ActiveMQ) in it
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0", "-c", "standalone-full.xml"]
